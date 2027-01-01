"""Regenerate aligned avatar SVGs, Android masks, and the expression catalog.

Paths use a fixed head and a shortened torso for the approved waist-up framing.
The source directory contains generated tint masks; icons and references are separate.
"""

from pathlib import Path
import math
import os
import re
import json
from math import degrees
from curves import round_contours, maximum_join_angle, contours, join_angle
from smooth_expressions import refine_expressions

root = Path(__file__).resolve().parents[2]
src = root / "assets/avatar"
popkit = Path(os.environ.get("POPKIT_DIR", root.parent / "popkit"))
res = popkit / "popkit/src/main/res/drawable"
if not res.is_dir():
    raise SystemExit("PopKit drawable directory not found. Set POPKIT_DIR to its repository path.")
art = {}


def rr(x, y, w, h, r):
    k = 0.5522847498
    return (
        f"M{x+r},{y} H{x+w-r} C{x+w-r+k*r},{y} {x+w},{y+r-k*r} {x+w},{y+r} V{y+h-r} "
        f"C{x+w},{y+h-r+k*r} {x+w-r+k*r},{y+h} {x+w-r},{y+h} H{x+r} C{x+r-k*r},{y+h} "
        f"{x},{y+h-r+k*r} {x},{y+h-r} V{y+r} C{x},{y+r-k*r} {x+r-k*r},{y} {x+r},{y} Z"
    )


def ellipse(x, y, rx, ry):
    k = 0.5522847498
    return (
        f"M{x},{y-ry} C{x+k*rx},{y-ry} {x+rx},{y-k*ry} {x+rx},{y} C{x+rx},{y+k*ry} "
        f"{x+k*rx},{y+ry} {x},{y+ry} C{x-k*rx},{y+ry} {x-rx},{y+k*ry} {x-rx},{y} "
        f"C{x-rx},{y-k*ry} {x-k*rx},{y-ry} {x},{y-ry} Z"
    )


def pair(fn):
    return fn(84) + fn(116)


def ribbon(x, y, w=18, h=7):
    return (
        f"M{x},{y} C{x+w*.25},{y+h} {x+w*.7},{y+h+2} {x+w},{y+h-1} Q{x+w+3},{y+h-4} "
        f"{x+w-1},{y+h-5} C{x+w*.65},{y+h-3} {x+w*.3},{y+h-4} {x+4},{y-2} Q{x},{y-5} "
        f"{x},{y} Z"
    )


base = (
    "M87,153 Q77,153 72,163 Q68,171 65,183 L46,250 Q43,260 54,260 H146 Q157,260 "
    "154,250 L135,183 Q132,171 128,163 Q123,153 113,153 Z"
)
waist = rr(73, 240, 54, 20, 3) + rr(85, 237, 4, 10, 1) + rr(111, 237, 4, 10, 1)
for style in [
    "crew",
    "hoodie",
    "collar",
    "kurta",
    "sari",
    "sherwani",
    "kimono",
    "hanbok",
    "agbada",
    "blazer",
    "denim_jacket",
    "athleisure",
]:
    art["outfit_" + style] = base
    details = {
        "crew": waist,
        "hoodie": rr(86, 205, 28, 20, 7) + rr(90, 159, 3, 23, 1.5) + rr(107, 159, 3, 23, 1.5) + waist,
        "collar": "M87,153 Q100,166 113,153 L109,171 Q105,172 100,164 Q95,172 91,171 Z" + waist,
        "kurta": rr(98, 156, 4, 36, 2) + ellipse(100, 170, 1.5, 1.5) + ellipse(100, 180, 1.5, 1.5) + waist,
        "sari": "M114,153 Q119,152 123,156 L85,230 Q82,235 77,232 L73,228 Z" + rr(81, 235, 38, 7, 2) + waist,
        "sherwani": rr(96, 153, 8, 13, 3)
        + rr(99, 166, 2, 73, 1)
        + "".join(ellipse(105, y, 2, 2) for y in [175, 189, 203, 217])
        + waist,
        "kimono": (
            "M85,154 Q100,172 117,195 Q118,198 114,201 Q110,202 108,198 L82,162 Q80,156 "
            "85,154 Z M115,154 Q118,156 116,160 L100,181 L96,175 Z"
        )
        + rr(78, 211, 44, 13, 4)
        + waist,
        "hanbok": "M86,154 Q99,167 115,184 Q117,187 114,189 Q111,191 108,187 L83,162 Q80,157 86,154 Z"
        + rr(79, 191, 42, 8, 3)
        + ribbon(102, 187, 12, 7)
        + waist,
        "agbada": rr(87, 156, 26, 45, 11) + rr(61, 203, 7, 34, 3) + rr(132, 203, 7, 34, 3) + waist,
        "blazer": (
            "M87,153 Q90,153 92,157 L100,177 L108,157 Q110,153 113,153 L119,167 "
            "L108,183 L114,190 L101,221 L86,190 L92,183 L81,167 Z"
        )
        + rr(85, 224, 12, 4, 2)
        + rr(106, 224, 12, 4, 2)
        + waist,
        "denim_jacket": rr(98, 157, 4, 80, 2)
        + rr(84, 183, 12, 15, 3)
        + rr(105, 183, 12, 15, 3)
        + rr(75, 230, 50, 7, 2)
        + waist,
        "athleisure": rr(66, 197, 7, 31, 3)
        + rr(127, 197, 7, 31, 3)
        + rr(99, 155, 2, 83, 1)
        + rr(84, 184, 9, 4, 2)
        + waist,
    }
    art["outfit_" + style + "_detail"] = details[style]
# All hair outlines use curves, including rounded tufts and tips.
cap = (
    "M49,82 V55 Q49,30 73,29 Q82,18 103,23 Q123,18 143,36 Q153,47 151,75 "
    "L148,87 Q144,92 143,82 V66 Q142,52 130,53 Q111,61 94,54 Q77,48 67,55 "
    "Q57,58 57,73 V83 Q54,89 49,82 Z"
)
art["hair_crop_front"] = cap
art["hair_curls_front"] = (
    "M48,83 Q41,76 46,66 Q36,55 45,46 Q40,34 54,30 Q55,18 69,22 Q77,12 89,20 "
    "Q100,10 112,20 Q126,12 134,25 Q149,24 151,38 Q163,45 155,58 Q160,70 151,83 "
    "Q144,90 142,78 V65 Q138,57 130,60 Q119,66 109,59 Q99,66 88,59 Q77,65 68,59 "
    "Q59,59 58,68 V80 Q57,89 48,83 Z"
)
art["hair_pixie_front"] = (
    "M48,83 Q43,60 51,43 Q59,24 79,25 Q97,13 123,25 Q147,29 152,50 Q154,60 "
    "147,64 Q137,66 130,58 Q119,51 110,62 Q105,69 96,66 Q92,64 96,58 Q77,68 "
    "63,61 Q58,64 57,79 Q55,89 48,83 Z"
)
art["hair_mohawk_front"] = (
    "M83,59 Q77,47 84,38 Q78,26 91,21 Q88,8 101,8 Q114,8 111,21 Q124,26 117,38 "
    "Q124,47 117,59 Q111,63 106,55 Q101,50 96,56 Q90,64 83,59 Z"
)
for name in ["long", "bun", "bob", "braids", "ponytail", "afro", "locs", "wavy"]:
    art["hair_" + name + "_front"] = cap if name not in ["afro", "wavy"] else art["hair_curls_front"]
    art["hair_" + name + "_back"] = rr(43, 31, 114, 151 if name in ["long", "wavy", "locs", "braids"] else 110, 38)
art["hair_bun_back"] += ellipse(100, 32, 24, 20)
art[
    "hair_ponytail_back"
] += "M143,53 Q173,47 172,79 Q171,101 160,125 Q154,137 147,130 Q140,123 149,106 Q157,82 144,76 Z"
art["hair_afro_back"] = ellipse(100, 76, 66, 64)
art["hair_bob_back"] = rr(40, 29, 120, 119, 35)
art["hair_wavy_back"] = (
    "M48,52 Q46,23 75,24 Q101,12 129,25 Q155,28 154,56 Q169,71 157,91 Q172,112 "
    "157,135 Q173,157 151,177 Q147,196 126,186 H74 Q53,196 49,177 Q27,157 "
    "43,135 Q28,112 43,91 Q31,72 48,52 Z"
)
for name in ["braids", "locs"]:
    art["hair_" + name + "_back"] = rr(48, 32, 104, 87, 30) + "".join(
        rr(x, 83, 13, 105, 6.5) for x in ([41, 55, 132, 146] if name == "braids" else [40, 51, 62, 126, 137, 148])
    )
# Reference contours are measured from the user-approved sheet, in the native frame.
study = json.loads((src / "reference/traced-study.json").read_text())
styles = list(study["measurements"])
# Glasses share eye centers; hollow rings use opposite winding via evenOdd.
art["accessory_round_glasses"] = (
    ellipse(84, 92, 19, 23)
    + ellipse(84, 92, 16, 20)
    + ellipse(116, 92, 19, 23)
    + ellipse(116, 92, 16, 20)
    + rr(97, 88, 6, 3, 1.5)
)
art["accessory_square_glasses"] = (
    rr(65, 69, 36, 44, 10)
    + rr(68, 72, 30, 38, 7)
    + rr(99, 69, 36, 44, 10)
    + rr(102, 72, 30, 38, 7)
    + rr(98, 86, 4, 3, 1.5)
)
art["accessory_hoops"] = (
    ellipse(44, 107, 6, 10) + ellipse(44, 107, 3, 7) + ellipse(156, 107, 6, 10) + ellipse(156, 107, 3, 7)
)


# Compress the torso to the waist-up target without changing facial geometry.
def torso(path):
    tokens = re.findall(r"[a-zA-Z]|[-+]?(?:\d*\.\d+|\d+)", path)
    result = []
    i = 0
    command = None
    counts = {"M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "Q": 4, "a": 7}
    while i < len(tokens):
        if tokens[i].isalpha():
            command = tokens[i]
            result.append(command)
            i += 1
            if command in ["Z", "z"]:
                continue
        n = counts[command]
        values = list(map(float, tokens[i : i + n]))
        i += n
        if command == "a":
            values[1] *= 53 / 116
            values[6] *= 53 / 116
        elif command == "V":
            values[0] = 129 + (values[0] - 144) * 53 / 116
        elif command != "H":
            for j in range(1, n, 2):
                values[j] = 129 + (values[j] - 144) * 53 / 116
        result.append(",".join(f"{v:.3f}".rstrip("0").rstrip(".") for v in values))
    return " ".join(result)


for key in art:
    if key.startswith("outfit_") or key == "neck":
        art[key] = torso(art[key])


# Align alternative hair/glasses with the measured eye line and shorter head frame.
def align(path):
    tokens = re.findall(r"[a-zA-Z]|[-+]?(?:\d*\.\d+|\d+)", path)
    result = []
    i = 0
    command = None
    counts = {"M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "Q": 4, "a": 7}
    while i < len(tokens):
        if tokens[i].isalpha():
            command = tokens[i]
            result.append(command)
            i += 1
            if command in ["Z", "z"]:
                continue
        n = counts[command]
        values = list(map(float, tokens[i : i + n]))
        i += n
        if command == "a":
            values[1] *= 0.94
            values[6] *= 0.94
        elif command == "V":
            values[0] = values[0] * 0.94 - 5
        elif command != "H":
            for j in range(1, n, 2):
                values[j] = values[j] * 0.94 - 5
        result.append(",".join(f"{v:.3f}".rstrip("0").rstrip(".") for v in values))
    return " ".join(result)


for key in art:
    if key.startswith(("hair_", "accessory_")):
        art[key] = align(art[key])
art.update(study["paths"])
# Fit broad head/ear contours through the measured anchors, avoiding raster noise.
art["face_round"] = (
    "M75,27 H125 C138.807,27 150,38.193 150,52 V104 C150,117.807 138.807,129 "
    "125,129 H75 C61.193,129 50,117.807 50,104 V52 C50,38.193 61.193,27 75,27 Z"
)
art["ears"] = ellipse(47.2, 80.1, 10.1, 12.2) + ellipse(154.5, 80.1, 9.7, 12.2)
# The swept hair's outside contour narrows above the temples; tuck its scalp under it.
art["face_sweep"] = (
    "M75,27 H125 C132,27 143,40 143,50 H150 V104 C150,117.807 138.807,129 "
    "125,129 H75 C61.193,129 50,117.807 50,104 V50 H57 C57,40 68,27 75,27 Z"
)
art["outfit_crew"] = "M79.5,129 H120.5 V134 C129,134 132,136.5 135,143 L149,182 H51 L65,143 C68,136.5 71,134 79.5,134 Z"
art["neck"] = rr(79.5, 128, 41, 10, 1)
# Independently painted lens counters keep bridge/rim overlaps solid.
frame_parts = {
    "accessory_round_glasses": [
        ellipse(82, 80, 18, 22) + ellipse(82, 80, 15.5, 19.5),
        ellipse(118, 80, 18, 22) + ellipse(118, 80, 15.5, 19.5),
        "M98,77 C99,74.5 101,74.5 102,77 L102,80 C100.5,78.5 99.5,78.5 98,80 Z",
        (
            "M65,74 C61,72 57,71 54,72 Q52,73 54,74.5 C57,74 60,74.5 64,77 Z M135,74 "
            "C139,72 143,71 146,72 Q148,73 146,74.5 C143,74 140,74.5 136,77 Z"
        ),
    ],
    "accessory_square_glasses": [
        rr(63, 58, 36, 44, 11) + rr(65.5, 60.5, 31, 39, 8.5),
        rr(101, 58, 36, 44, 11) + rr(103.5, 60.5, 31, 39, 8.5),
        "M98,76 C99,73.5 101,73.5 102,76 V79 C100.5,77.5 99.5,77.5 98,79 Z",
        (
            "M64,73 C60,70.5 56,70 53,71.5 Q51.5,73 53.5,74 C57,73 60,74 63.5,76 Z "
            "M136,73 C140,70.5 144,70 147,71.5 Q148.5,73 146.5,74 C143,73 140,74 "
            "136.5,76 Z"
        ),
    ],
}
sun_left = "M65,62 C75,60 88,60 98,63 C100,69 99,84 95,92 C90,100 73,99 67,94 C62,88 60,72 61,66 Q61,63 65,62 Z"
sun_right = (
    "M135,62 C125,60 112,60 102,63 C100,69 101,84 105,92 C110,100 127,99 133,94 C138,88 140,72 139,66 Q139,63 135,62 Z"
)
lens_left = "M67,65 C77,63 87,63 95,65 C97,72 96,84 93,89 C88,96 75,96 69,91 C64,86 63,72 64,67 Q64,65 67,65 Z"
lens_right = (
    "M133,65 C123,63 113,63 105,65 C103,72 104,84 107,89 C112,96 125,96 131,91 C136,86 137,72 136,67 Q136,65 133,65 Z"
)
art["accessory_sunglasses_lenses"] = lens_left + lens_right
frame_parts["accessory_sunglasses_frame"] = [
    sun_left + lens_left,
    sun_right + lens_right,
    "M97,67 C99,65.5 101,65.5 103,67 L103,71 C101,69.5 99,69.5 97,71 Z",
    (
        "M62,66 C58,64.5 55,64 52,65 Q50,66.5 52,68 C55,67 58,68 62,69 Z M138,66 "
        "C142,64.5 145,64 148,65 Q150,66.5 148,68 C145,67 142,68 138,69 Z"
    ),
]
art["accessory_sunglasses_reflection"] = (
    "M70,68 C74,67 78,67 82,67 Q85,67 82.5,69.5 L70.5,74 Q67,75 67.5,72 "
    "Q67.5,69 70,68 Z M109,68 C113,67 117,67 121,67 Q124,67 121.5,69.5 "
    "L109.5,74 Q106,75 106.5,72 Q106.5,69 109,68 Z"
)
for name, parts in frame_parts.items():
    art[name] = " ".join(parts)
refine_expressions(art, ellipse, rr)

# Round sharp joins in every contour, including independent lens counters.
audit = {}
for name, path in list(art.items()):
    parts = frame_parts.get(name, [path])
    radius = (
        0.25
        if name.startswith(("expression_", "face_")) or name == "nose"
        else 0.8 if name.startswith(("hair_", "outfit_")) else 0.65
    )
    before = sum(
        join_angle(cs[i], cs[(i + 1) % len(cs)]) > 0.07
        for part in parts
        for cs in contours(part)
        for i in range(len(cs))
    )
    rounded = [round_contours(part, radius) for part in parts]
    after = max(maximum_join_angle(part) for part in rounded)
    audit[name] = {"roundedJoins": before, "maximumJoinAngleDegrees": round(degrees(after), 4)}
    art[name] = " ".join(rounded)
    if name in frame_parts:
        frame_parts[name] = rounded
assert max(v["maximumJoinAngleDegrees"] for v in audit.values()) < 4.1
(src / "previews/curve-audit.json").write_text(
    json.dumps(
        {"assetCount": len(audit), "roundedJoins": sum(v["roundedJoins"] for v in audit.values()), "assets": audit},
        indent=2,
    )
    + "\n"
)
# Remove replaced masks, retaining source/runtime parity.
for f in src.glob("*.svg"):
    f.unlink()
for f in res.glob("popkit_avatar_*.xml"):
    f.unlink()
for name, path in art.items():
    even = name.startswith("accessory_")
    parts = frame_parts.get(name, [path])
    svg_paths = "".join(
        f'<path fill="#000000" fill-rule="{("evenodd" if even else "nonzero")}" d="{part}"/>' for part in parts
    )
    xml_paths = "".join(
        (
            f'<path android:fillColor="#FF000000" '
            f'android:fillType="{("evenOdd" if even else "nonZero")}" '
            f'android:pathData="{part}"/>'
        )
        for part in parts
    )
    (src / (name + ".svg")).write_text(
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 182">{svg_paths}</svg>\n'
    )
    (res / ("popkit_avatar_" + name + ".xml")).write_text(
        (
            f'<vector xmlns:android="http://schemas.android.com/apk/res/android" '
            f'android:width="200dp" android:height="182dp" android:viewportWidth="200" '
            f'android:viewportHeight="182">{xml_paths}</vector>\n'
        )
    )
# Preview is composed from the exact same masks used at runtime.
palette = study["palette"]
colors = {
    "face_round": palette["skin"],
    "face_sweep": palette["skin"],
    "ears": palette["skin"],
    "neck": palette["shirt"],
    "nose": palette["nose"],
    "hair_sweep_front": palette["hair"],
    "outfit_crew": palette["shirt"],
    "outfit_crew_detail": palette["waist"],
    "outfit_waist_loops": palette["loops"],
}
parts = [
    (
        '<svg xmlns="http://www.w3.org/2000/svg" width="1000" height="765" '
        'viewBox="0 0 1000 765"><rect width="1000" height="765" fill="#fff"/>'
    )
]
for i, name in enumerate(styles):
    x = 25 + (i % 4) * 245
    y = 25 + (i // 4) * 245
    parts.append(
        (
            f'<g transform="translate({x},{y})"><rect width="220" height="202" rx="20" '
            f'fill="#DAF1FC"/><g transform="translate(10,10)">'
        )
    )
    layers = (
        ["neck", "outfit_crew", "outfit_crew_detail", "outfit_waist_loops", "ears", "face_sweep"]
        + ["expression_" + name + "_" + suffix for suffix in ["white", "iris", "marks"]]
        + ["nose", "expression_" + name + "_mouth"]
        + ["expression_" + name + "_" + s for s in ["tears", "sparkle"]]
        + ["hair_sweep_front"]
    )
    for layer in layers:
        if layer not in art:
            continue
        color = colors.get(
            layer,
            (
                palette["white"]
                if layer.endswith("_white")
                else (
                    "#EF8B99"
                    if name == "heart_eyes" and layer.endswith("_sparkle")
                    else (
                        "#FFCE51"
                        if layer.endswith("_sparkle")
                        else (
                            "#35B7E9"
                            if layer.endswith("_tears")
                            else (
                                palette["mouth"]
                                if layer.endswith("_mouth")
                                and name not in ["laugh", "happy_tears", "starstruck", "heart_eyes", "surprised"]
                                else "#A74F38" if layer.endswith("_mouth") else palette["iris"]
                            )
                        )
                    )
                )
            ),
        )
        parts.append(f'<path fill="{color}" d="{art[layer]}"/>')
    parts.append(
        (
            f'</g><text x="110" y="229" text-anchor="middle" font-family="sans-serif" '
            f'font-size="16" fill="#414141">{name.replace("_"," ").title()}</text></g>'
        )
    )
parts.append("</svg>")
(src / "previews/body-expressions.svg").write_text("".join(parts))
print(f"Generated {len(art)} aligned SVG/VectorDrawable masks and a native expression sheet.")
