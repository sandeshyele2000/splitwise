# SplitEasy mascot assets

The approved character is the purple octopus in [the supplied turnaround](reference_turnaround.png). Preserve its lavender body, dark plum contours, large white eyes, pink cheeks, pale belly and rounded tentacles when creating future poses.

Six static illustrations were generated with the built-in `image_gen` tool. The turnaround supplied character identity; the generated Welcome pose supplied the rendering reference for the other five. Exact prompts and reference order are recorded in [prompts.json](prompts.json).

## Asset catalog

Each PNG is 1254 × 1254 pixels with a transparent RGBA background. Android resources live in `app/src/main/res/drawable-nodpi` so Android does not apply density-based resampling. These are the canonical output files; this folder keeps the source reference and generation notes.

| Asset | Preview | Intended placement |
| --- | --- | --- |
| [Welcome](../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_welcome.png) | <img src="../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_welcome.png" width="160" alt="Purple octopus waving"> | Welcome screen greeting |
| [Empty groups](../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_empty_groups.png) | <img src="../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_empty_groups.png" width="160" alt="Octopus holding a blue group card"> | Groups after a successful fetch returns no groups |
| [Settled up](../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_settled_up.png) | <img src="../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_settled_up.png" width="160" alt="Octopus celebrating beside a green checkmark"> | A group with financial history and confirmed zero outstanding balances |
| [Expense saved](../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_expense_saved.png) | <img src="../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_expense_saved.png" width="160" alt="Octopus holding a checked receipt"> | Brief feedback after the server confirms an expense was saved |
| [Empty history](../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_empty_history.png) | <img src="../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_empty_history.png" width="160" alt="Octopus inspecting an empty activity card"> | Successfully loaded history with no matching transactions |
| [Retry](../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_retry.png) | <img src="../../client/mobile/android/app/src/main/res/drawable-nodpi/mascot_retry.png" width="160" alt="Reassuring octopus holding a blue retry arrow"> | Recoverable loading or connection errors, paired with clear error text and an action |

## Integration guidance

- The mascot is used on Welcome and Home, in empty Groups and History, in initial loading-error states, and beside confirmed settled group balances. The expense-saved pose remains prepared for future non-blocking success feedback.
- Welcome uses a centered hero illustration. Home uses a compact pose against the theme's secondary container with its paired foreground color. Empty and settled states use the standard illustration size on existing borderless surfaces. The green commit and blue navigation button hierarchy remains in place.
- Render using an image painter with `ContentScale.Fit`, preserving the square aspect ratio and original colors. Use theme size tokens and avoid icon tinting.
- The alpha background supports light and dark surfaces. Keep the character as an accent and retain the app's semantic button colors.
- When adjacent text already explains the state, use a null content description for the decorative illustration. Keep headings, amounts, status text and controls accessible on their own.
- Show success illustrations only for confirmed results. Keep uncertain writes actionable through the existing reconciliation and idempotency flow. A retry illustration alone must never imply a financial write failed.
- Static PNGs do not require Rive. Welcome uses an optional short Compose entrance fade that follows system animation duration. Rive integration remains blocked on separate rigged/exported `.riv` artwork; these PNG files are flattened illustrations.

## Verification

All six PNGs were visually reviewed for character consistency. A read-only PNG decode confirmed their dimensions, RGBA format and both fully transparent and opaque pixels. No background removal, resizing or recoloring was applied after generation.

`SEIllustration` preserves artwork colors and aspect ratio. Its compact, standard and hero sizes come from runtime-overridable theme dimensions. The independent Storybook app includes a copy of the Welcome PNG as `sample_illustration.png` to preview sizing and accessibility without depending on the app module.
