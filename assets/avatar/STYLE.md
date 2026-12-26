# Avatar style comparison

![Regenerated vector catalog](previews/catalog.svg)

Reference examined: [Duolingo's avatar article](https://blog.duolingo.com/avatar-creator/),
including its avatar grid and builder screenshots. This compares those screenshots,
not every feature in the current Duolingo app.

| Aspect | Previous SplitEasy artwork | Duolingo reference | Regenerated SplitEasy artwork |
| --- | --- | --- | --- |
| Head | Tall oval portrait, tapered chin | Broad rounded rectangles, short geometric jaw | Broad rounded box, curved-bottom and angular variants |
| Eyes | Far apart, large pupils with white highlights | Close paired vertical pills; solid pupils and expressive lids | Close pill pair, solid pupils, open/half-lidded/happy options |
| Expression | Broad default open grin, pink cheeks, prominent nose | Small curved marks; expression comes mainly from eyes/brows | Small mouth/nose marks, restrained grin; no glossy glints or cheek masks |
| Hair | Portrait-style sweep | Large, simplified graphic masses | Chunky crop, sweep, scalloped curls, wavy long hair and bun |
| Body | Wide shoulders and detailed hoodie/shirt | Minimal trapezoids or broad blocks | Simple trapezoid tops and reduced clothing details |
| Frame/color | Circular portrait, subdued pastel backgrounds | Square or rounded-square tiles, flat contrasting colors | Theme-rounded square builder tiles, stronger flat backgrounds; Account's host still crops its portrait to a circle |
| Editor | Text tabs, large labeled color cards, complete-avatar thumbnails | Compact feature icons, small swatches, dense feature-specific tiles | Existing accessible editor retained; its controls are still different from the reference |
| Catalog | Three eye styles and three mouths, single accessory slot | Coordinated expressions, body choices, facial hair/headwear and more | Same saved-choice catalog retained; no new expression/body/headwear categories in this artwork pass |

The earlier implementation matched the broad interaction pattern, but the artwork
was a generic cartoon portrait. The revised masks address that difference directly.
They are manually authored vectors based on the reference's visual proportions,
not extracted Duolingo production assets, so pixel identity is not claimed.

Saved string IDs, schema version, API and account persistence remain compatible.
That redraw used 33 masks; four obsolete gloss/cheek/teeth layers were removed.

## Expanded catalog follow-up

The current implementation now has 85 masks: six faces, eight eyes, six noses,
fourteen hairstyles and twelve outfits. See [the expanded vector catalog](previews/expressive.svg).
Hair uses a custom HSV/hex color sheet, and the builder has a full-width rectangular
preview stage. The comparison table above records the initial redraw baseline;
its starter-catalog and large-color-card descriptions no longer describe the hair
editor. Text category tabs and independent expression choices remain distinct from
Duolingo’s icon rail and coordinated expression presets.
