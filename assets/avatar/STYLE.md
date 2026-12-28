# Approved avatar style

![Native expression sheet](previews/body-expressions.svg)

The [approved sample](reference/approved-expression-study.png) guides the native
artwork: broad rounded head, large close eyes, connected white iris notches,
rounded hair masses, small teardrop nose, coordinated expressions and waist-up
clothing. There are no eyebrows or independent nose/mouth selectors.

The six skin/nose pairs are fixed (Peach is sampled from the painted reference rather than its printed swatch label) in `SEAvatarColors`:

| Skin | Face | Nose |
| --- | --- | --- |
| Porcelain | #FFE0D3 | #E8AE98 |
| Peach | #F8AD97 | #D9795B |
| Golden | #DE8E73 | #B85F45 |
| Tan | #B97656 | #8F4B34 |
| Brown | #95543C | #69331F |
| Deep | #70443E | #47231D |

References informing the approved study:
[Duolingo avatar creator](https://blog.duolingo.com/avatar-creator/) and
[Duolingo shape language](https://blog.duolingo.com/shape-language-duolingos-art-style/).
The native masks implement the approved study; they are not claimed to be
pixel-identical to Duolingo production assets.

The current paths are traced from the approved sheet and normalized to a 100-unit
face width. The torso is 53 units from face bottom to waist crop. Default brown
hair is #7F392B, the shirt #41A4C6, waist band #2381A5 and loops #227495.
The seven-part Android reference check measures geometry against the original
raster crop; functional editor tests remain separate.
