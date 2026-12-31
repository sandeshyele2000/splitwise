# Mascot empty/error state audit

Reviewed Android feature screen state branches and all mascot resource usages on
2026-12-31. This is source/asset inspection; new layouts are not emulator-verified.

## Missing illustrations corrected

| Location | State | Artwork |
| --- | --- | --- |
| Account friends | Empty list; initial load failure | Empty history; retry |
| Home recent activity | Empty list; failure without cached activity | Empty history; retry |
| Activity | Failure without cached transactions | Retry |
| Personal Analytics and Home summary | No currencies or zero period spending | Empty history |
| Personal Analytics and Home summary | Failure without cached analytics | Retry |
| Groups search | No matching groups | Empty groups |
| Friends and group friend picker | Empty list; initial load failure | Empty history; retry |
| Member profile | Initial load failure | Retry |
| Group category insights | No spending; category data unavailable | Empty history; retry |
| Add expense group selection | No groups; initial load failure | Empty groups; retry |
| Previously settled expenses | Load failure without cached records | Retry |
| Session restoration | Restoration failure | Retry |
| Invitation sharing/preview | Failure without metadata/preview | Retry |
| Full photo viewer | Photo load failure | Retry |

Illustrations are untinted, centered and use the shared compact dimension in
embedded sections. Adjacent text describes each state, so artwork is decorative.
Friend picker errors suppress the simultaneous empty state. Cached content keeps
compact error/retry feedback instead of adding another large illustration.

## Existing correct usage retained

- Welcome uses the welcome mascot with Fit framing.
- Empty Groups uses empty-groups artwork; initial Groups failure uses retry.
- Empty Activity and group Expenses use empty-history artwork.
- Missing group details uses retry artwork.
- Balances uses settled-up only for an actually settled balance; otherwise the
  empty-history mascot is shown. Recorded-settlement emptiness avoids duplicating
  an illustration immediately above it.
- Shared SEIllustration uses ContentScale.Fit without tint or cropping.

## Compact inline feedback retained

A mascot is not added to field validation, sign-in/registration errors, avatar
save/conflict errors, sign-out/profile refresh errors, payment/save/delete
failures with existing content, invitation-link validation, group creation form
errors, optional budget emptiness, pagination errors, or friend add/remove
failures. These remain attached to their fields/content/actions and retain their
existing recovery controls. Photo thumbnails keep their small text/retry state;
only the full viewer adds artwork, avoiding overflow in fixed-ratio thumbnails.

## Asset limits

All six mascot resources are square transparent PNGs. Empty-groups, welcome and
expense-saved artwork has nontransparent pixels touching a source canvas edge;
Fit framing preserves the supplied file but cannot restore any artwork absent
from that source. No asset was regenerated or edited. The expense-saved mascot
is currently unused; existing successful saves navigate back instead of opening
an additional confirmation screen.
