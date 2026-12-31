"""Rounded mouth contours; eye geometry stays exactly as authored in the approved study."""


def refine_expressions(art, ellipse, rounded_rect):
    smile = (
        "M83,108 C87,113 92,116 99,115 C101.8,114.6 102.6,118.6 99.8,119 "
        "C91,120.5 84,116.7 80,110.2 C78.6,107.8 81.6,105.6 83,108 Z"
    )
    for name in ["soft_smile", "curious", "side_eye", "wink"]:
        art[f"expression_{name}_mouth"] = smile
    art["expression_neutral_mouth"] = (
        "M92,111 C97,112.3 103,112.3 108,111 C110.5,110.3 111.5,113.7 109,114.4 "
        "C103.5,116 96.5,116 91,114.4 C88.5,113.7 89.5,110.3 92,111 Z"
    )
    art["expression_unimpressed_mouth"] = rounded_rect(92, 112, 18, 4, 2)
    art["expression_surprised_mouth"] = ellipse(100, 115, 6, 8)
    art["expression_worried_mouth"] = (
        "M88,114 C93,109 102,109 108,113 C110.5,114.7 108,118 106,116 "
        "C101,113 95,113 91,117 C89,119 86,116 88,114 Z"
    )
