#!/usr/bin/env python3
"""Seed a running API and verify analytics using independent expected totals.

Use a disposable local database. Each run creates uniquely named test accounts
and groups; it intentionally retains the data for inspection.
"""

import argparse
import csv
import io
import json
import uuid
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import date, datetime, timedelta, timezone
from decimal import Decimal, ROUND_HALF_UP
from urllib.error import HTTPError
from urllib.request import Request, urlopen


def fixed(value):
    return str(Decimal(value).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:8080")
    parser.add_argument("--expenses", type=int, default=240)
    parser.add_argument("--report", help="Optional JSON verification report path")
    args = parser.parse_args()
    if args.expenses < 12:
        parser.error("--expenses must be at least 12")
    request_count = 0
    checks = []

    def call(method, path, token=None, body=None, expected=200, headers=None):
        nonlocal request_count
        request_count += 1
        request_headers = {"Content-Type": "application/json", **(headers or {})}
        if token:
            request_headers["Authorization"] = "Bearer " + token
        req = Request(
            args.base_url.rstrip("/") + path,
            data=json.dumps(body).encode() if body is not None else None,
            headers=request_headers,
            method=method,
        )
        try:
            response = urlopen(req, timeout=30)
        except HTTPError as error:
            response = error
        with response:
            content = response.read().decode()
            assert response.status == expected, (method, path, response.status, content)
            if "text/csv" in response.headers.get("Content-Type", ""):
                assert "attachment;" in response.headers["Content-Disposition"]
                return list(csv.reader(io.StringIO(content)))
            return json.loads(content) if content else None

    assert call("GET", "/api/ready") is not None
    suffix = uuid.uuid4().hex[:12]
    users, tokens = [], []
    for index in range(4):
        credentials = {
            "email": f"analytics-{suffix}-{index}@example.com",
            "password": "local-verification-password-123",
        }
        user = call("POST", "/api/auth/register", body={**credentials, "name": f"Example {index}"}, expected=201)
        login = call("POST", "/api/auth/login", body=credentials)
        users.append(user["id"])
        tokens.append(login["token"])
    owner, member, third, outsider = users
    group = call("POST", "/api/groups", tokens[0], {"name": f"Analytics verification {suffix}", "currency": "INR"}, 201)
    group_id = group["id"]
    path = f"/api/groups/{group_id}"
    for user in users[1:3]:
        call("POST", path + "/members", tokens[0], {"userId": user}, 201)

    today = datetime.now(timezone.utc).date()
    end = today + timedelta(days=1)
    start = end - timedelta(days=31)
    previous_start = start - timedelta(days=31)
    query = f"?from={start}&to={end}"
    expenses = {}

    def expected_shares(amount, split_type, participants):
        ids = sorted(p["userId"] for p in participants)
        if split_type == "equal":
            quotient, remainder = divmod(amount, len(ids))
            return {user: quotient + (index < remainder) for index, user in enumerate(ids)}
        if split_type == "exact":
            return {p["userId"]: p["amount"] for p in participants}
        basis = {p["userId"]: p["basisPoints"] for p in participants}
        shares = {user: amount * basis[user] // 10000 for user in ids}
        order = sorted(ids, key=lambda user: (-(amount * basis[user] % 10000), user))
        for user in order[: amount - sum(shares.values())]:
            shares[user] += 1
        return shares

    def remember(response, payload):
        shares = expected_shares(payload["amount"], payload["splitType"], payload["participants"])
        assert {s["userId"]: s["amount"] for s in response["shares"]} == shares
        expenses[response["id"]] = {**payload, "id": response["id"], "version": response["version"], "shares": shares}

    for index in range(args.expenses):
        amount = 1001 + index * 37
        participants = users[:3] if index % 5 else users[:2]
        kind = ["equal", "exact", "percentage"][index % 3]
        parts = [{"userId": user} for user in participants]
        if kind == "exact":
            for offset, part in enumerate(parts):
                part["amount"] = amount if offset == 0 else 0
        elif kind == "percentage":
            for offset, part in enumerate(parts):
                part["basisPoints"] = 10000 - 2000 * (len(parts) - 1) if offset == 0 else 2000
        origin = previous_start if index < args.expenses // 2 else start
        expense_day = origin + timedelta(days=index % 31)
        payload = {
            "description": "=SUM(1,2)" if index % 60 == 0 else f"Expense {index}, example",
            "paidBy": users[index % 3],
            "amount": amount,
            "splitType": kind,
            "participants": parts,
            "expenseDate": str(expense_day),
            "category": ["food", "transport", "accommodation", "groceries"][index % 4],
        }
        remember(call("POST", path + "/expenses", tokens[0], payload, 201), payload)
    checks.append("Seeded expenses through HTTP with equal, exact, and percentage split assertions")

    current_ids = [key for key, e in expenses.items() if start <= date.fromisoformat(e["expenseDate"]) < end]
    changed = expenses[current_ids[0]]
    update = {key: value for key, value in changed.items() if key not in ("id", "version", "shares")}
    update.update(
        description="Updated expense",
        category="shopping",
        expenseDate=str(start),
        amount=changed["amount"] + 101,
        splitType="equal",
        participants=[{"userId": user} for user in users[:3]],
        paidBy=member,
    )
    detail = f"{path}/expenses/{changed['id']}"
    version_headers = {"Expense-Version": str(changed["version"])}
    remember(call("PUT", detail, tokens[0], update, headers=version_headers), update)
    call("PUT", detail, tokens[0], update, 409, version_headers)
    deleted = expenses.pop(current_ids[1])
    call(
        "DELETE",
        f"{path}/expenses/{deleted['id']}",
        tokens[0],
        expected=204,
        headers={"Expense-Version": str(deleted["version"])},
    )
    # Two competing edits of the same version must yield one winner.
    selected = expenses[current_ids[2]]
    payloads = [
        {
            **{key: value for key, value in selected.items() if key not in ("id", "version", "shares")},
            "description": f"Concurrent editor {index}",
        }
        for index in range(2)
    ]

    def competing_update(payload):
        req = Request(
            args.base_url.rstrip("/") + f"{path}/expenses/{selected['id']}",
            data=json.dumps(payload).encode(),
            method="PUT",
            headers={
                "Content-Type": "application/json",
                "Authorization": "Bearer " + tokens[0],
                "Expense-Version": str(selected["version"]),
            },
        )
        try:
            response = urlopen(req, timeout=30)
        except HTTPError as error:
            response = error
        with response:
            return response.status, json.loads(response.read()), payload

    with ThreadPoolExecutor(max_workers=2) as executor:
        outcomes = list(executor.map(competing_update, payloads))
    request_count += 2
    assert sorted(status for status, _, _ in outcomes) == [200, 409], outcomes
    for status, response, payload in outcomes:
        if status == 200:
            remember(response, payload)
    checks.append("Expense edits, deletion, stale versions, and concurrent update conflict")

    def metrics(rows, user=None):
        amounts = [
            (e, e["amount"] if user is None else e["shares"][user]) for e in rows if user is None or user in e["shares"]
        ]
        total = sum(amount for _, amount in amounts)
        categories = Counter()
        for e, amount in amounts:
            categories[e["category"]] += amount
        return amounts, total, categories

    def verify_metrics(actual, user=None):
        current = [e for e in expenses.values() if start <= date.fromisoformat(e["expenseDate"]) < end]
        previous = [e for e in expenses.values() if previous_start <= date.fromisoformat(e["expenseDate"]) < start]
        rows, total, categories = metrics(current, user)
        _, old_total, _ = metrics(previous, user)
        assert actual["totalSpent"] == str(total)
        assert actual["expenseCount"] == len(rows)
        assert actual["summary"] == {
            "averageExpense": fixed(Decimal(total) / len(rows)) if rows else "0.00",
            "largestExpense": str(max((amount for _, amount in rows), default=0)),
        }
        comparison = actual["comparison"]
        assert comparison["from"] == str(previous_start) and comparison["to"] == str(start)
        assert comparison["previousTotal"] == str(old_total)
        assert comparison["changeAmount"] == str(total - old_total)
        expected_percent = (
            fixed(Decimal(total - old_total) * 100 / old_total) if old_total else ("0.00" if total == 0 else None)
        )
        assert comparison["changePercent"] == expected_percent
        assert actual["spendingByCategory"] == [
            {"category": category, "amount": str(amount)}
            for category, amount in sorted(categories.items(), key=lambda item: (-item[1], item[0]))
            if amount > 0
        ]
        cumulative = 0
        for point, trend in zip(actual["spendingOverTime"], actual["categoryTrends"], strict=True):
            period_rows = [
                (e, amount) for e, amount in rows if point["periodStart"] <= e["expenseDate"] < point["periodEnd"]
            ]
            amount = sum(value for _, value in period_rows)
            cumulative += amount
            assert point["amount"] == str(amount) and point["cumulativeAmount"] == str(cumulative)
            assert trend["periodStart"] == point["periodStart"] and trend["periodEnd"] == point["periodEnd"]
            assert {item["category"]: int(item["amount"]) for item in trend["categories"]} == {
                category: sum(value for e, value in period_rows if e["category"] == category)
                for category, value in categories.items()
                if value > 0
            }
        assert cumulative == total
        return total

    for interval in ("day", "month"):
        report = call("GET", path + "/analytics" + query + "&interval=" + interval, tokens[1])
        total = verify_metrics(report)
        assert report["personalSpending"]["userId"] == member
        verify_metrics(report["personalSpending"], member)
        for row in report["spendingByMember"]:
            user = row["userId"]
            current = [e for e in expenses.values() if str(start) <= e["expenseDate"] < str(end)]
            assert int(row["paid"]) == sum(e["amount"] for e in current if e["paidBy"] == user)
            assert int(row["share"]) == sum(e["shares"].get(user, 0) for e in current)
    checks.append("Group and personal summaries, equal-length comparisons, daily/monthly trends, and cumulative totals")

    budget_body = {"from": str(start), "to": str(end), "amount": max(1, total // 2)}
    budget = call("POST", path + "/budgets", tokens[0], budget_body, 201)
    assert int(budget["spent"]) == total and int(budget["remaining"]) == budget_body["amount"] - total
    assert budget["utilizationPercent"] == fixed(Decimal(total) * 100 / budget_body["amount"])
    budget_path = f"{path}/budgets/{budget['id']}"
    call("PUT", budget_path, tokens[1], budget_body, 403, {"Budget-Version": "1"})
    updated_budget = call(
        "PUT", budget_path, tokens[0], {**budget_body, "amount": total + 100}, headers={"Budget-Version": "1"}
    )
    assert updated_budget["version"] == 2 and updated_budget["remaining"] == "100"
    call("DELETE", budget_path, tokens[0], expected=409, headers={"Budget-Version": "1"})
    food_spent = sum(
        e["amount"] for e in expenses.values() if str(start) <= e["expenseDate"] < str(end) and e["category"] == "food"
    )
    food_budget = call("POST", path + "/budgets", tokens[0], {**budget_body, "category": "food"}, 201)
    assert int(food_budget["spent"]) == food_spent
    call("DELETE", f"{path}/budgets/{food_budget['id']}", tokens[0], expected=204, headers={"Budget-Version": "1"})
    checks.append(
        "Group/category budget progress, over-budget reporting, permissions, updates, conflicts, and deletion"
    )

    balances = defaultdict(int)
    for e in expenses.values():
        balances[e["paidBy"]] += e["amount"]
        for user, share in e["shares"].items():
            balances[user] -= share
    debtor = min(balances, key=balances.get)
    creditor = max(balances, key=balances.get)
    payment_amount = max(1, min(-balances[debtor], balances[creditor]) // 2)
    payment = {"fromUserId": debtor, "toUserId": creditor, "amount": payment_amount}
    settlement = call("POST", path + "/settlements", tokens[0], payment, 201)
    call(
        "POST",
        path + "/settlements",
        tokens[0],
        {**payment, "amount": max(abs(value) for value in balances.values()) + 1},
        409,
    )
    call("DELETE", f"{path}/settlements/{settlement['id']}", tokens[0], expected=204)
    settlement = call("POST", path + "/settlements", tokens[0], payment, 201)
    balances[debtor] += payment_amount
    balances[creditor] -= payment_amount
    settlement_report = call("GET", path + "/analytics/settlements" + query, tokens[1])
    assert settlement_report["totalRepaid"] == str(payment_amount) and settlement_report["settlementCount"] == 1
    assert int(settlement_report["outstanding"]) == sum(max(value, 0) for value in balances.values())
    assert {row["userId"]: int(row["outstandingNet"]) for row in settlement_report["byMember"]} == dict(balances)
    unchanged = call("GET", path + "/analytics" + query, tokens[1])
    verify_metrics(unchanged)
    history = call("GET", path + "/analytics/balances" + query + "&interval=day", tokens[1])
    assert not history["openingAvailable"] and not history["periods"][0]["available"]
    assert history["periods"][-1]["available"] and history["periods"][-1]["partial"]
    assert {row["userId"]: int(row["net"]) for row in history["periods"][-1]["balances"]} == dict(balances)
    checks.append(
        "Partial settlements, overpayment rejection, undo, current outstanding, and audit-based balance history"
    )

    exported = call("GET", path + "/analytics/export.csv" + query, tokens[1])
    current = sorted(
        (e for e in expenses.values() if str(start) <= e["expenseDate"] < str(end)),
        key=lambda e: (e["expenseDate"], e["id"]),
    )
    assert len(exported) == len(current) + 1
    for row, expected_expense in zip(exported[1:], current, strict=True):
        assert int(row[0]) == expected_expense["id"] and int(row[5]) == expected_expense["amount"]
        assert row[6] == "INR" and int(row[7]) == expected_expense["shares"].get(member, 0)
        description = expected_expense["description"]
        assert row[3] == ("'" + description if description.startswith("=") else description)
    checks.append("CSV content, filters, row ordering, quoting, and requesting member shares")
    for suffix in ("/analytics", "/analytics/settlements", "/analytics/balances", "/analytics/export.csv"):
        call("GET", path + suffix + query, expected=401)
        call("GET", path + suffix + query, tokens[3], expected=403)
        call("GET", path + suffix + "?from=bad&to=" + str(end), tokens[0], expected=400)
    checks.append("Authentication, group membership, and query validation for every analytics endpoint")

    output = {
        "status": "passed",
        "groupId": group_id,
        "createdExpenses": args.expenses,
        "remainingExpenses": len(expenses),
        "currentPeriodExpenses": len(current),
        "currentPeriodTotal": str(total),
        "httpRequests": request_count,
        "from": str(start),
        "to": str(end),
        "checks": checks,
    }
    if args.report:
        with open(args.report, "w", encoding="utf-8") as report_file:
            json.dump(output, report_file, indent=2)
            report_file.write("\n")
    print(json.dumps(output, indent=2))


if __name__ == "__main__":
    main()
