package com.sandesh.spliteasy.feature.ledger

import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.data.remote.SessionInterceptor
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.dto.BudgetRequest
import com.sandesh.spliteasy.data.remote.dto.CreateGroupRequest
import com.sandesh.spliteasy.data.remote.dto.ExpenseParticipant
import com.sandesh.spliteasy.data.remote.dto.ExpenseRequest
import com.sandesh.spliteasy.data.remote.dto.LoginRequest
import com.sandesh.spliteasy.data.remote.dto.MemberRequest
import com.sandesh.spliteasy.data.remote.dto.RegisterRequest
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class LedgerLiveTest {
    @Test
    fun androidClientCompletesTheLedgerJourneyAgainstDisposableBackend() = runBlocking {
        val port =
            InstrumentationRegistry.getArguments().getString("ledgerSmokePort")?.toIntOrNull()
        assumeNotNull(port)
        val base = "http://10.0.2.2:$port/".toHttpUrl()
        val json = Json { ignoreUnknownKeys = true }
        var token: String? = null
        val client =
            OkHttpClient.Builder()
                .addInterceptor(SessionInterceptor(base, { token }) { _, _ -> token = null })
                .build()
        val retrofit =
            Retrofit.Builder()
                .baseUrl(base)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
        val auth = retrofit.create(AuthApi::class.java)
        val groups = retrofit.create(GroupsApi::class.java)
        val ledger = retrofit.create(LedgerApi::class.java)

        val password = "disposable-ledger-test-password"
        val owner =
            auth.register(
                RegisterRequest("Ledger Owner", "owner-${UUID.randomUUID()}@example.test", password)
            )
        val member =
            auth.register(
                RegisterRequest(
                    "Ledger Member",
                    "member-${UUID.randomUUID()}@example.test",
                    password,
                )
            )
        token = auth.login(LoginRequest(owner.email, password)).token
        val group = groups.createGroup(CreateGroupRequest("Ledger Test", "USD"))
        ledger.addMember(group.id, MemberRequest(member.id))
        assertEquals(
            setOf(owner.id, member.id),
            ledger.members(group.id, 100).map { it.userId }.toSet(),
        )
        assertEquals(
            member.name,
            ledger.members(group.id, 100).single { it.userId == member.id }.name,
        )

        val request =
            ExpenseRequest(
                "Dinner",
                1250,
                owner.id,
                "exact",
                listOf(
                    ExpenseParticipant(owner.id, amount = 750),
                    ExpenseParticipant(member.id, amount = 500),
                ),
                "2026-04-17",
                "food",
            )
        val receiptKey = UUID.randomUUID().toString()
        val expense = ledger.createExpense(group.id, receiptKey, request)
        assertEquals(expense.id, ledger.createExpense(group.id, receiptKey, request).id)
        val edited =
            ledger.updateExpense(
                group.id,
                expense.id,
                expense.version,
                request.copy(description = "Trip dinner"),
            )
        assertEquals("Trip dinner", ledger.expense(group.id, edited.id).description)
        assertEquals(listOf(edited.id), ledger.expenses(group.id, 0).map { it.id })

        val analytics = ledger.analytics(group.id, "2026-04-01", "2026-05-01")
        assertEquals("1250", analytics.totalSpent)
        assertEquals("750", analytics.personalSpending.totalSpent)
        val budgetRequest = BudgetRequest("food", "2026-04-01", "2026-05-01", 2000)
        val budget = ledger.createBudget(group.id, budgetRequest)
        assertEquals("750", budget.remaining)
        val revisedBudget =
            ledger.updateBudget(
                group.id,
                budget.id,
                budget.version,
                budgetRequest.copy(amount = 3000),
            )
        assertEquals("1750", ledger.budgets(group.id, 0).single().remaining)
        ledger.deleteBudget(group.id, revisedBudget.id, revisedBudget.version)

        val payment = ledger.balances(group.id).suggestedPayments.single()
        assertEquals(500L, payment.amount)
        val settlement = ledger.settle(group.id, payment)
        assertEquals(settlement.id, ledger.settlements(group.id, 0).single().id)
        assertTrue(ledger.balances(group.id).suggestedPayments.isEmpty())
        ledger.undoSettlement(group.id, settlement.id)
        ledger.deleteExpense(group.id, edited.id, edited.version)
        assertTrue(ledger.expenses(group.id, 0).isEmpty())
    }
}
