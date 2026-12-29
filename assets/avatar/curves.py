"""Authoring helpers for tangent-continuous, closed cubic avatar contours."""

from math import acos, hypot, tan
import re


def add(a, b):
    return a[0] + b[0], a[1] + b[1]


def sub(a, b):
    return a[0] - b[0], a[1] - b[1]


def mul(a, n):
    return a[0] * n, a[1] * n


def length(a):
    return hypot(*a)


def mix(a, b, t):
    return add(mul(a, 1 - t), mul(b, t))


def unit(a):
    return mul(a, 1 / max(length(a), 1e-12))


def line(a, b):
    return a, mix(a, b, 1 / 3), mix(a, b, 2 / 3), b


def contours(path):
    """Expand absolute authoring commands to closed cubic Bezier contours."""
    tokens = re.findall(r"[A-Za-z]|[-+]?(?:\d*\.\d+|\d+)(?:[eE][-+]?\d+)?", path)
    result, segments = [], []
    cursor = start = (0.0, 0.0)
    command = None
    index = 0
    counts = {"M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "Q": 4}
    while index < len(tokens):
        if tokens[index].isalpha():
            command = tokens[index]
            index += 1
            if command == "Z":
                if length(sub(cursor, start)) > 1e-7:
                    segments.append(line(cursor, start))
                if segments:
                    result.append(segments)
                segments, cursor = [], start
                continue
        if command not in counts:
            raise ValueError(f"Unsupported avatar path command: {command}")
        values = list(map(float, tokens[index : index + counts[command]]))
        index += counts[command]
        if command == "M":
            if segments:
                raise ValueError("Avatar contours must close before a new Move")
            cursor = start = tuple(values)
            command = "L"
            continue
        if command in ["L", "H", "V"]:
            end = (
                tuple(values)
                if command == "L"
                else (values[0], cursor[1]) if command == "H" else (cursor[0], values[0])
            )
            segment = line(cursor, end)
        elif command == "Q":
            control, end = tuple(values[:2]), tuple(values[2:])
            segment = cursor, mix(cursor, control, 2 / 3), mix(end, control, 2 / 3), end
        else:
            segment = cursor, tuple(values[:2]), tuple(values[2:4]), tuple(values[4:])
        if any(length(sub(point, cursor)) > 1e-7 for point in segment[1:]):
            segments.append(segment)
        cursor = segment[-1]
    if segments:
        raise ValueError("Avatar contours must be closed")
    return result


def split(curve, t):
    a, b, c = (mix(curve[i], curve[i + 1], t) for i in range(3))
    d, e = mix(a, b, t), mix(b, c, t)
    f = mix(d, e, t)
    return (curve[0], a, d, f), (f, e, c, curve[-1])


def point(curve, t):
    return split(curve, t)[0][-1]


def arc_length(curve):
    points = [point(curve, i / 16) for i in range(17)]
    return sum(length(sub(b, a)) for a, b in zip(points, points[1:]))


def trim_parameter(curve, distance, end=False):
    low, high = 0.0, 1.0
    for _ in range(20):
        middle = (low + high) / 2
        piece = split(curve, middle)[1 if end else 0]
        measured = arc_length(piece)
        if (measured > distance) != end:
            high = middle
        else:
            low = middle
    return (low + high) / 2


def tangent(curve, end=False):
    points = list(reversed(curve)) if end else curve
    for candidate in points[1:]:
        delta = sub(points[0], candidate) if end else sub(candidate, points[0])
        if length(delta) > 1e-8:
            return unit(delta)
    return (1.0, 0.0)


def join_angle(before, after):
    a, b = tangent(before, True), tangent(after)
    return acos(max(-1.0, min(1.0, a[0] * b[0] + a[1] * b[1])))


def round_contours(path, radius=0.7):
    """Round only sharp joins, preserving the existing curves and winding.

    Every added fillet is tangent to both adjacent trimmed curves. Trim distances
    are limited to one quarter of each segment, keeping short features intact.
    """
    output = []
    for curves in contours(path):
        count = len(curves)
        lengths = [arc_length(curve) for curve in curves]
        cuts = [
            (
                min(radius, lengths[i] * 0.24, lengths[(i + 1) % count] * 0.24)
                if join_angle(curves[i], curves[(i + 1) % count]) > 0.07
                else 0.0
            )
            for i in range(count)
        ]
        trimmed = []
        for i, curve in enumerate(curves):
            start_cut, end_cut = cuts[i - 1], cuts[i]
            start_t = trim_parameter(curve, start_cut) if start_cut else 0.0
            end_t = trim_parameter(curve, end_cut, True) if end_cut else 1.0
            piece = split(curve, end_t)[0]
            if start_t:
                piece = split(piece, start_t / end_t)[1]
            trimmed.append(piece)
        rounded = []
        for i, curve in enumerate(trimmed):
            rounded.append(curve)
            if cuts[i]:
                following = trimmed[(i + 1) % count]
                angle = join_angle(curve, following)
                handle = cuts[i] * max(0.3, (4 / 3) * tan(angle / 4) / max(tan(angle / 2), 1e-8))
                a, b = curve[-1], following[0]
                rounded.append(
                    (a, add(a, mul(tangent(curve, True), handle)), sub(b, mul(tangent(following), handle)), b)
                )

        def fmt(p):
            return f"{p[0]:.5f},{p[1]:.5f}"

        output.append("M" + fmt(rounded[0][0]))
        output.extend("C" + " ".join(fmt(p) for p in curve[1:]) for curve in rounded)
        output.append("Z")
    return " ".join(output)


def maximum_join_angle(path):
    return max(
        (join_angle(curves[i], curves[(i + 1) % len(curves)]) for curves in contours(path) for i in range(len(curves))),
        default=0.0,
    )
