"""Trace the approved expression study and refresh its independent test crop.

Authoring tool only: requires Pillow, NumPy and OpenCV in a separate environment.
Runtime and regular generation require none of these packages.
"""

from pathlib import Path
import os
from PIL import Image
import numpy as np, cv2, json, math

root = Path(__file__).resolve().parents[2]
a = np.array(Image.open(root / "assets/avatar/reference/approved-expression-study.png").convert("RGB"))
styles = [
    "neutral",
    "soft_smile",
    "unimpressed",
    "side_eye",
    "curious",
    "surprised",
    "wink",
    "laugh",
    "worried",
    "starstruck",
    "happy_tears",
    "heart_eyes",
]
xs = [75, 403, 732, 1061]
ys = [111, 406, 687]
ends = [356, 638, 920]
art = {}
metrics = {}
masks = {}


def largest(mask, n=1, minarea=5):
    count, labels, stats, _ = cv2.connectedComponentsWithStats(mask.astype("uint8"))
    ids = sorted(range(1, count), key=lambda i: stats[i, cv2.CC_STAT_AREA], reverse=True)
    return np.isin(labels, [i for i in ids[:n] if stats[i, cv2.CC_STAT_AREA] >= minarea]).astype("uint8")


def path(mask, left, bottom, scale, minarea=3):
    sigma = 4.0 if np.count_nonzero(mask) > 2500 else 2.0
    mask = cv2.resize(mask.astype("float32"), None, fx=4, fy=4, interpolation=cv2.INTER_LINEAR)
    mask = (cv2.GaussianBlur(mask, (17, 17), sigma) > 0.45).astype("uint8")
    contours, _ = cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    parts = []
    for contour in contours:
        if cv2.contourArea(contour) < minarea * 16:
            continue
        points = cv2.approxPolyDP(contour, 3.2, True)[:, 0, :].astype(float) / 4 - 0.375
        points[:, 0] = 50 + (points[:, 0] - left) * scale
        points[:, 1] = 129 + (points[:, 1] - bottom) * scale

        def fmt(p):
            return f"{p[0]:.3f},{p[1]:.3f}"

        # Closed cubic interpolation keeps the traced contours smooth at display scale.
        parts.append("M" + fmt(points[0]))
        for i, p in enumerate(points):
            q = points[(i + 1) % len(points)]
            prev = points[(i - 1) % len(points)]
            nxt = points[(i + 2) % len(points)]
            t1 = q - prev
            t2 = nxt - p
            c1 = p + t1 / max(np.linalg.norm(t1), 0.001) * min(np.linalg.norm(q - p), np.linalg.norm(p - prev)) * 0.33
            c2 = q - t2 / max(np.linalg.norm(t2), 0.001) * min(np.linalg.norm(q - p), np.linalg.norm(nxt - q)) * 0.33
            if np.linalg.norm(q - p) > 15:
                parts.append("L" + fmt(q))
                continue
            parts.append("C" + fmt(c1) + " " + fmt(c2) + " " + fmt(q))
        parts.append("Z")
    return " ".join(parts)


def hexmedian(v, mask):
    return "#" + "".join(f"{int(x):02X}" for x in np.median(v[mask > 0], axis=0))


for i, name in enumerate(styles):
    x0 = xs[i % 4]
    y0 = ys[i // 4]
    v = a[y0 : ends[i // 4], x0 : x0 + 314].copy()
    h, w = v.shape[:2]
    r, g, b = [v[:, :, c].astype(float) for c in range(3)]
    Y, X = np.mgrid[:h, :w]
    skin = largest((r > 225) & (g > 125) & (g < 215) & (b < 200) & (r - g > 30) & (Y < h - 35), minarea=1000)
    bottom = np.where(skin)[0].max()
    row = np.where(skin[bottom - 30])[0]
    left, right = row.min(), row.max()
    scale = 100 / (right - left)
    # Locate features in normalized head coordinates, independently for each sheet cell.
    nx = 50 + (X - left) * scale
    ny = 129 + (Y - bottom) * scale

    def roi(x1, y1, x2, y2):
        return (nx >= x1) & (nx <= x2) & (ny >= y1) & (ny <= y2)

    white = largest((r > 230) & (g > 225) & (b > 215) & (np.abs(r - b) < 25) & roi(61, 52, 139, 104), n=2, minarea=50)
    # Solid pupil contours include the exact connected white notch from the study.
    dark = (r < 115) & (g < 115) & (b < 125) & (np.abs(r - g) < 20) & roi(62, 53, 138, 106)
    ink = largest(dark, n=2, minarea=12)
    nose = largest((r > 145) & (r < 235) & (g < 160) & (r - g > 55) & roi(89, 86, 112, 110), minarea=8)
    mouth = largest((r > 110) & (r < 230) & (g < 155) & (r - g > 45) & roi(72, 106, 126, 125), minarea=8)
    tears = (
        largest((b > 170) & (r < 100) & (g > 120) & roi(25, 82, 175, 115), n=2, minarea=8)
        if name == "happy_tears"
        else np.zeros_like(skin)
    )
    accent = np.zeros_like(skin)
    if name == "starstruck":
        accent = largest((r > 210) & (g > 140) & (g < 235) & (b < 135) & roi(62, 53, 138, 106), n=2, minarea=8)
    if name == "heart_eyes":
        accent = largest(
            (r > 200) & (g > 50) & (g < 180) & (b > 85) & (b < 210) & (b > g + 15) & roi(62, 53, 138, 106),
            n=2,
            minarea=8,
        )
    # One closed eyelid for Wink, two for Laugh/Happy tears; the remaining dark shapes are pupils.
    marks = ink.copy() if name in ["laugh", "happy_tears"] else np.zeros_like(skin)
    if name in ["laugh", "happy_tears"]:
        ink[:] = 0
    if name == "wink":
        marks = ink * (nx > 100)
        ink = ink * (nx < 100)
    for suffix, mask in [
        ("white", white),
        ("iris", ink),
        ("marks", marks),
        ("mouth", mouth),
        ("tears", tears),
        ("sparkle", accent),
    ]:
        d = path(mask, left, bottom, scale)
        if d:
            art[f"expression_{name}_{suffix}"] = d
    metrics[name] = {
        "faceLeft": int(left + x0),
        "faceBottom": int(bottom + y0),
        "faceWidth": int(right - left),
        "scale": scale,
        "eyeBounds": list(map(int, cv2.boundingRect(white))),
        "mouthBounds": list(map(int, cv2.boundingRect(mouth))),
    }
    if name == "soft_smile":
        hair = largest((r < 200) & (g < 115) & (b < 100) & (r > 1.4 * g) & (ny < 96), minarea=200)
        ears = skin * ((nx < 53) | (nx > 147))
        face = skin * ((nx >= 50) & (nx <= 150))
        # The hidden forehead keeps the 100×102 head complete for bald hairstyles.
        face = np.maximum(face, (hair * (ny >= 27) * roi(50, 27, 150, 129)).astype("uint8"))
        shirt = largest((b > 120) & (g > 100) & (r < 100) & (ny >= 128), minarea=200)
        shirt[ny < 135] = roi(79.5, 128.5, 120.5, 135)[ny < 135]
        waist = largest((r < 65) & (g < 155) & (b < 190) & (b > 120) & (ny > 160), minarea=20)
        loops = largest((r < 45) & (g < 120) & (b < 170) & (ny > 160), n=4, minarea=4)
        for key, mask in [
            ("face_round", face),
            ("ears", ears),
            ("nose", nose),
            ("hair_sweep_front", hair),
            ("outfit_crew", shirt),
            ("outfit_crew_detail", waist),
            ("outfit_waist_loops", loops),
        ]:
            art[key] = path(mask, left, bottom, scale)
        palette = {
            k: hexmedian(v, m)
            for k, m in [
                ("skin", skin),
                ("hair", hair),
                ("nose", nose),
                ("mouth", mouth),
                ("shirt", shirt),
                ("waist", waist),
                ("loops", loops),
                ("iris", ink),
                ("white", white),
            ]
        }
        masks = {
            "left": int(left),
            "bottom": int(bottom),
            "scale": scale,
            "source": v,
            "skin": skin,
            "hair": hair,
            "shirt": shirt,
            "waist": waist,
            "loops": loops,
            "white": white,
            "iris": ink,
            "nose": nose,
            "mouth": mouth,
        }
# Goldens come from the approved raster, not the new paths. Match the same coordinate frame.
left = masks.pop("left")
bottom = masks.pop("bottom")
scale = masks.pop("scale")
v = masks.pop("source")
M = np.float32([[scale, 0, 50 - left * scale], [0, scale, 129 - bottom * scale]])
golden = cv2.warpAffine(
    v, M, (200, 182), flags=cv2.INTER_LINEAR, borderMode=cv2.BORDER_CONSTANT, borderValue=(251, 244, 229)
)
popkit = Path(os.environ.get("POPKIT_DIR", root.parent / "popkit"))
if not (popkit / "popkit/src/main/res/drawable").is_dir():
    raise SystemExit("PopKit drawable directory not found. Set POPKIT_DIR to its repository path.")
assets = popkit / "popkit/src/androidTest/assets"
assets.mkdir(parents=True, exist_ok=True)
Image.fromarray(golden).save(assets / "avatar-approved-soft-smile.png")
palette.update(
    {
        "backgroundSky": "#" + "".join(f"{c:02X}" for c in a[150, 100]),
        "backgroundSand": "#" + "".join(f"{c:02X}" for c in a[150, 430]),
    }
)
output = {
    "reference": "approved-expression-study.png",
    "viewport": [200, 182],
    "head": [100, 102],
    "palette": palette,
    "measurements": metrics,
    "paths": art,
}
(root / "assets/avatar/reference/traced-study.json").write_text(json.dumps(output, indent=2) + "\n")
print(json.dumps({"palette": palette, "soft_smile": metrics["soft_smile"], "paths": len(art)}, indent=2))
