# SplitEasy avatars

[Native expression sheet](previews/body-expressions.svg) · [Approved visual target](reference/approved-expression-study.png)

The approved expression study is the visual target. Runtime artwork consists of
97 tintable SVG/VectorDrawable masks, bundled in the standalone design system.
The purple octopus remains the separate app mascot.

Run `python3 assets/avatar/generate.py` from the repository root to regenerate
aligned editable SVGs, Android resources and the preview from the same paths.
Every mask uses a transparent **200 × 182** waist-up viewport. The fixed head is
**100 × 102** units; body width scales the clothing without changing the face.
Source paths are original native artwork based on the approved study, rather than
extracted Duolingo production assets.

- Twelve complete expressions: Neutral, Soft smile, Unimpressed, Side-eye,
  Curious, Surprised, Wink, Laugh, Worried, Starstruck, Happy tears and Heart eyes.
- Large close eyes, with a connected white notch at the upper-left of each open
  pupil. Closed lids stay ink; open pupils support six eye colors.
- One fixed teardrop nose. Six skin/nose pairs are defined explicitly in
  `PopKitAvatarColors`; no dynamic light/dark mixing. No eyebrows or nose/mouth tabs.
- Three body widths, fourteen softly rounded hairstyles with an HSV/hex picker,
  ten selectable outfits (plus two legacy outfits), six clothing colors, five accessories and six backgrounds.
- Six icon categories: Body, Hair, Expression, Outfit, Accessories, Background.

The app and embedded Storybook consume the published PopKit resources, so Android APKs
include all artwork without downloads or access to this source directory.
`PopKitAvatarStage` frames the waist-up character in the profile and editor;
`PopKitAvatarFraming.Head` provides enlarged feature thumbnails.

Schema **V4** saves a coordinated expression and omits eyes, mouth and nose.
Backend validation and OpenAPI retain V1–V3. Android maps their independent facial
choices to the closest preset; skin, hair, outfit, accessories and colors survive.
The Saver retains reserved legacy slots and appends the new expression ID.

## Measured reference fidelity

`reference/traced-study.json` stores contours measured directly from the approved
sheet, rather than hand approximations. The Soft smile face is 139 source pixels
wide; all paths normalize this to 100 units, with the face bottom at y=129. The
viewport ends at y=182. The waist-up torso is therefore 53 units tall, instead of
the previous 76. Eye, nose, mouth, hair and waist contours follow the source. Broad head, ear and shirt curves fit the measured anchors to avoid magnifying pixel noise.
The iris contours include their connected white notches directly.

`trace_reference.py` is an optional authoring tool requiring Pillow, NumPy and
OpenCV in a temporary environment. Normal generation uses only Python's standard
library and the checked-in contour data. The Android reference test compares the
actual Compose render to an independent raster crop of the approved sheet.
Native paths preserve editable colors; the reference's subtle raster texture is
flattened to fixed palette colors.

## Glasses and contour smoothing

Round and square frames paint each lens counter independently from the bridge and
side arms, preventing overlapping even-odd paths from punching holes in the rims.
Sunglasses add opaque lenses, separate frame/reflection masks and hide the eye
layers underneath. The Extras tab exposes all five accessory choices.

`curves.py` converts authoring contours to cubic Beziers and rounds sharp joins
with tangent-matched fillets. It retains contour winding and lens holes. The
small facial-feature radius preserves the reference; hair and clothing use a
larger radius. Rounded rectangles and ovals use circular cubic arcs. Generation
asserts a maximum remaining join angle below 4.1 degrees and records every mask
in [the curve audit](previews/curve-audit.json). All 97 masks are checked, including
alternate hairstyles and clothing.

## Current outfit selection and stage scale

The builder offers ten outfits. Sari and Sherwani are retired from selection;
their stable IDs and render masks remain readable for previously saved profiles.
`PopKitAvatarOutfit.selectableEntries` is the active picker/catalog list.

Builder and Account use `PopKitAvatarStage` at `avatarStageScale = 0.85`. The character
is bottom-aligned to keep the waist at the stage edge. The full-width background,
settings overlay and touch area keep their original sizes.

Mouth endpoints use rounded cubic contours and Neutral has a very slight smile, authored in `smooth_expressions.py`. The eyes, pupil notches and widths
remain those of the approved study. The generator applies the shared join-rounding
audit and regenerates matching SVG/runtime assets and the preview together.

The exporter writes Android assets into the sibling PopKit checkout. Set
`POPKIT_DIR=/absolute/path/to/popkit` for another location. Review and release
those changes in PopKit, then update SplitEasy’s pinned library version.
