# SplitEasy avatars

Original flat vector artwork for the reusable Android design-system avatar builder.
The editing pattern is inspired by Duolingo's live preview and feature selectors:
https://blog.duolingo.com/avatar-creator/
No Duolingo artwork is included. This human profile avatar is separate from the purple octopus mascot.

## Assets and coordinates

- Editable sources: these SVG files; all use a **200 × 200** artboard, transparent background, and `currentColor` masks.
- Packaged Android assets: `client/mobile/android/designsystem/src/main/res/drawable/se_avatar_*.xml`.
- Catalog and stable IDs: `SEAvatarConfig.kt` in `designsystem/components/avatar`.
- Colors: `SEAvatarColors.kt`; override `SETheme(avatarColors = …)` at runtime.
- Artwork geometry is fixed; never crop individual layers or give them different viewports.
- Background → rear hair → neck → outfit/detail → ears → face → nose/blush → brows → eyes → mouth/detail → front hair → accessory.
- `accessory_*` uses a 3.5-unit round stroke. All other layers are solid masks. The renderer applies palette tints.

## Starter catalog

| Feature | Choices |
| --- | --- |
| Face | Round, oval, angular |
| Skin | Porcelain, peach, golden, tan, brown, deep |
| Hair | None, crop, sweep, curls, long, bun |
| Hair color | Ink, brown, chestnut, gold, silver, coral |
| Eyes | Bright, almond, happy |
| Smile | Smile, grin, soft smile |
| Outfit | Crew neck, hoodie, collared; six colors |
| Accessory | None, round glasses, square glasses, hoops |
| Background | Sky, mint, rose, sand, lilac, cloud |

V1 has one accessory slot. Extending this catalog requires matching stable IDs in the
Go whitelist, OpenAPI and Kotlin catalog, new vector/SVG layers, renderer mappings,
localized labels and Storybook coverage. Never persist Android resource IDs or enum ordinals.
Unknown IDs display safe defaults; the app prevents editing unsupported configurations.

## Bundling

The design-system Android library owns the vector resources. Both the standalone
app and Storybook depend on that library, so Gradle includes the assets automatically.
The root SVG sources are design files, not runtime dependencies. No CDN, download,
Rive runtime, image-generation service or additional dependency is needed.

## Revised visual direction

See [STYLE.md](STYLE.md) for the reference comparison. The regenerated set uses
33 flat geometric masks, closely paired pill eyes and rounded rectangular heads.
Builder previews use a proportional rounded square (`avatarCornerPercent`), so
small thumbnails keep the same geometry; profile hosts can clip
them to a circle. Existing saved choice IDs and schema version are unchanged.

## Expressive catalog

[View all twelve outfits and varied features](previews/expressive.svg).

The expanded set has **85 aligned vector masks**, six faces, eight eye styles,
six noses, fourteen hairstyles and twelve upper-body outfits. Shape choices remain
independent, so expressions can combine eyes, nose, face and smile. Sleepy and
focused eyes also change the eyebrows. New rear-hair masks sit behind the body;
long hair, braids, locs and ponytails stay aligned to the same shared artboard.

Outfit details use the theme's `outfitDetailBlend` for contrast. Clothing represents
stylized upper-body silhouettes and trims: Kurta, Sari, Sherwani, Kimono, Hanbok,
Agbada, Blazer, Denim Jacket and Athleisure join the original three tops.
Custom hair color is a validated opaque sRGB hex value and tints brows consistently.
Avatar schema V2 persists the nose and optional hex; V1 reads retain their default
button nose and named hair palette color.
