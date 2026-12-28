# Group invitations — initial design

Status: implemented in the working tree; device/API checks passed. Atlas deployment and domain verification require the configured public host and signing certificate.

## Agreed connection model

- Friend and group invitations are separate. Any signed-in user can share their
  friend invitation; only a group owner manages that group's invitation.
- Accepting a friend invitation creates a mutual connection immediately. Friends
  can then be chosen during group creation or added by the owner to an existing
  group. Accepting a group invitation creates no friendship.
- Member identity rows and friend rows open a read-only profile. Only friends,
  shared-group members and the profile owner can access that profile. Email and
  financial records are excluded. Sending a friend request from a profile is out
  of scope.
- Links use HTTPS only. The host, port and base path derive from the existing
  Android `API_BASE_URL` property. There is no custom-scheme fallback or separate
  invite-host setting. Atlas is assumed publicly reachable for deployment.


## Basic journey

Owner → Group details → Members → Invite members → Share link / Copy link / Show QR

Recipient → Open invite → Preview group → Sign in or register if needed → JOIN GROUP → Group details / Expenses

Opening, scanning or previewing an invite never adds someone automatically.

## Owner experience

- Show Invite members in the Members section and an Invite members shortcut in
  owner settings. Other members can view membership but cannot manage invites in
  the first version, matching today's owner-managed membership model.
- An invitation bottom sheet shows group artwork/name, a QR code, expiry, and
  Share link and Copy link actions. QR and link represent the same invitation.
- Propose one reusable active invitation per group, valid for seven days. Multiple
  recipients can join within that period; each account can join only once.
- Reopening the sheet reuses the current invitation. An expired or revoked link
  requires an explicit Create new invite action. Do not rotate on sheet opening.
- Revoke stops future joins immediately. Regenerate revokes the previous link and
  creates a new one, with confirmation that previously shared links will stop
  working. Revocation does not remove people who have already joined.

## Recipient experience

- A valid invite preview shows group name/artwork, currency and member count.
  Expenses, balances, member identities and avatars remain private until joining.
- JOIN GROUP is the single main blue action. A signed-out recipient signs in or
  registers, returns to the pending invite, and confirms membership explicitly.
  Preserve only the pending invitation through authentication and process restart;
  clear it after completion, cancellation or expiry. Revalidate after sign-in.
- Success opens the group's Expenses section and refreshes Groups and Members.
  Do not automatically include the new member in previous expenses or settlements.
- Existing members see OPEN GROUP, with no duplicate membership or error screen.
- Groups also gets a Join group entry that accepts a pasted invitation link.
  Avoid requiring an in-app camera scanner initially; external camera QR scanning
  can open the same link.
- If the app is absent, show a small web landing page with group preview, install
  guidance and Copy invite link. After installation, the recipient pastes that
  link in Join group. Do not promise automatic invite restoration through an app
  store installation without implementing and testing that separate capability.
- Build with the Atlas HTTPS `API_BASE_URL`. The manifest host/path and strict
  invite parser follow that same property; a plain HTTP development URL leaves
  share-link creation disabled. Supply the installed app's signing-certificate
  SHA-256 fingerprint(s) through `ANDROID_APP_SHA256` on the backend. Serve the
  root `/.well-known/assetlinks.json` without authentication or redirects.
- The current web fallback is a minimal, non-mutating preview with installation
  and reopen/paste instructions. It does not assume a Play Store listing exists
  or promise automatic continuation through an app-store installation.

## States and rules

| State | Expected behavior |
| --- | --- |
| Loading | Compact progress; prevent repeated submit |
| Invalid / deleted group | Invite unavailable; return to Groups |
| Expired / revoked | Explain that a fresh invitation is needed |
| Already a member | Open group |
| Group full | Show the current 100-member limit; no join |
| Offline / request failure | Retry; retain the invitation |
| Join response lost | Retry safely; membership is created at most once |
| Sign-in cancelled | Keep a dismissible pending preview; do not join |

## Backend behavior

- Migration 011 persists invitations and friendships. Owner-only create/read-active,
  revoke and regenerate operations are documented in OpenAPI.
- An opaque, unguessable token is produced by the existing secure-random API;
  only its digest is stored on the server, without logging raw invite tokens. Reuse
  established cryptographic libraries; no custom cryptographic construction.
  For reliable re-sharing without storing the raw token server-side, keep the
  active link in the existing encrypted, no-backup session store on the creating
  device. Session restore retains it; signing out clears it with the session. If unavailable (for example on a
  second device), show active expiry/revocation controls and offer explicit
  regeneration instead of silently replacing the link.
- Allow minimal preview only for valid tokens. Rate-limit token resolution and
  acceptance. Authentication is mandatory for accepting an invitation.
- Acceptance must atomically validate active status and server-side expiry,
  check membership, enforce the 100-member cap and create membership. Serialize
  acceptance against revocation/regeneration and concurrent capacity checks.
  Duplicate requests return the existing membership, including after a lost
  success response. Existing members retain group access when an invite expires.
- Keep the old owner-authorized member-add API compatible initially; the app
  uses invitation acceptance and never resumes global user discovery.

## Android and design-system behavior

- Follow Compose → ViewModel → concrete Repository → API. Reuse existing sheets,
  buttons, feedback, group artwork and session handling; keep invite state out of
  the design system.
- Invitation sharing, recipient preview, pending-invite handling and pasted-link
  entry are implemented. Shared `SEQrCode` has a Storybook example and hosts provide
  copy/share alternatives. HTTPS intents handle cold and warm starts; ZXing 3.6.0
  encodes QR codes.
- Keep invitation screens concise, with blue primary actions, neutral secondary
  actions, red revoke action, and a confirmation before replacing a shared link.

## Verification scope

1. Backend schema, permission/expiry/revocation/idempotency/capacity tests and API
   contracts. Include simultaneous joins, join versus revoke, invalid tokens,
   duplicate acceptance, existing members and preservation of old financial data.
2. Recipient preview and acceptance with authenticated pending-invite restoration.
3. Owner share/copy/QR management, pasted-link join, web landing and app routing.
4. HTTPS fixture client tests cover sign-in/pending-state continuation, account
   switching, encrypted session restoration, explicit acceptance, error and
   confirmation states, dark/large text, accessible member taps and QR decoding.
   Real public-domain verification and cold/warm launches from external apps must
   be checked on Atlas after configuring its actual hostname and signing cert.

## Separately requested avatar work — recorded, not implemented

- Reusable avatar group: first three members followed by +N for remaining members.
- Use on group cards, suggested settlements and other appropriate member summaries.
- Remove avatar backgrounds and display You for the current user.
- Evaluate privacy at each placement: never expose member avatars in public invite
  previews before joining. This design document does not implement these changes.
