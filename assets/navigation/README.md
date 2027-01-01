# SplitEasy navigation artwork

Original coordinated SVG artwork for Home, Groups, Activity and Account. Sources
use a 64 × 64 viewport, curved contours, rounded strokes, subtle highlights and
one shared blue/yellow/ink/paper palette. No downloaded icon pack is included.

Edit the SVG files, then regenerate Android VectorDrawables and the preview:

```sh
python3 assets/navigation/generate.py
```

Generated resources live in
`../popkit/popkit/src/main/res/drawable/popkit_nav_*.xml`.
The exporter supports paths and groups with path clipping; no bitmap, runtime
SVG parser or additional dependency is needed. Keep source paints within the
four colors defined by `PopKitNavigationColors`; use opacity for highlights/shading.

`popKitNavigationIcon()` loads the resources with AndroidX ImageVector and applies
runtime palette overrides while retaining path curves, strokes and clipping.
SplitEasy supplies the same navigation palette in light/dark mode and selected tabs.
Account has an explicit circular clip, so shoulders never escape its boundary.

Open `preview.svg` to compare all four icons against light and dark backgrounds.
The Android bottom bar continues to use the existing navigation icon size and
selected-tab container. Native rendering tests cover both themes/selection,
account clipping and runtime palette overrides in the PopKit repository.

The exporter writes Android assets into the sibling PopKit checkout. Set
`POPKIT_DIR=/absolute/path/to/popkit` for another location. Review and release
those changes in PopKit, then update SplitEasy’s pinned library version.
