# Friends, group invitations and Android links

Invitations use opaque tokens generated with the existing secure token helper.
Only token digests are stored in PostgreSQL. One seven-day active invitation is
allowed per sender for friends, and per group for group joins. An explicit POST
replaces the previous invitation; GET never rotates it. Revoke/regenerate affect
future acceptance only. Neither a public preview nor opening a URL accepts an
invitation.

| Method | Route | Access and result |
| --- | --- | --- |
| GET / POST / DELETE | `/api/me/friend-invite` | Signed-in sender reads metadata, creates/replaces, or revokes their friend invitation |
| GET / POST / DELETE | `/api/groups/{id}/invite` | Group owner reads metadata, creates/replaces, or revokes that group's invitation |
| POST | `/api/invites/preview` | Public; body `{"token":"..."}`; group name/currency/member count or sender display name, expiry, and optional signed-in relationship flags |
| POST | `/api/invites/accept` | Signed-in explicit acceptance; same token body; duplicate acceptance is safe |
| GET | `/api/friends?limit=100&offset=0` | Current user's mutual friends, with private profile fields excluded |
| GET | `/api/profiles/{id}` | Self, friend, or shared-group member only; no email or financial data |
| POST | `/api/groups/{id}/friends` | Group owner adds selected friends atomically; body `{"userIds":[1,2]}` |
| GET | `/invite/friend/{token}` / `/invite/group/{token}` | Minimal browser fallback, no membership mutation |
| GET | `/.well-known/assetlinks.json` | Public Android app/domain association, configured by signing fingerprints |

`POST /api/groups` additionally accepts optional `friendIds`, adding existing
friends and the owner in the same creation transaction. Omitting it preserves the
old contract. Direct owner-authorized membership endpoints remain compatible;
the global user directory remains removed.

Friend invitations establish one mutual friendship. Group invitations add only
membership and do not create friendships. No pending friend-request system or
request action on another member's profile is implemented.

## Correctness and privacy

- Group acceptance and adding friends share the existing group-row lock with
  expense and membership mutations. Concurrent joins cannot exceed 100 members.
- Friend acceptance locks the affected users in ID order and uses the unique,
  ordered friendship key. Acceptance and revocation serialize on the same owner
  or group lock; acceptance rereads validity after acquiring the lock.
- Existing expense shares and settlement history are never changed by joining.
- Public previews contain no member roster, avatar, email, balance or expense.
  Signed-in preview flags identify an already joined/connected account or the
  sender's own invite, so the app can offer Open group / View friends.
- Invite URLs are redacted in the application request logger. Query strings,
  tokens, bearer headers and request bodies are not logged. The reverse proxy
  must also redact `/invite/*` paths because the path contains a bearer token.
- Preview, acceptance and landing routes share a per-process limiter of 50
  requests/second with a burst of 100. HTTP 429 includes `Retry-After: 1`.
- Preview/accept errors use 404 for unknown tokens, 410 for revoked/expired,
  409 for capacity or an own-friend-invite conflict, and 401 for unauthenticated
  acceptance. Revocation does not remove friendships or memberships.

## Deploy on Atlas

1. Pull/build the updated backend and run `make migrate` with the migration role
   before restarting the API. Migration `011_invitations_friends.sql` adds the
   invitation and friendship tables. Existing data is preserved. Ensure runtime
   grants/default privileges include the new tables and identity sequences, as
   with previous migrations.
2. Set `ANDROID_APP_SHA256` to the SHA-256 certificate fingerprint of the app
   installed on test devices. Comma-separated fingerprints support multiple
   signed builds. Obtain it with Android's signing report or `keytool -list -v`
   against the appropriate keystore. For Play App Signing, use the app-signing
   certificate, not the upload certificate. Missing/invalid configuration returns
   503 from the association endpoint; it never silently trusts a certificate.
3. Route both `/invite/*` and `/.well-known/assetlinks.json` to this API through
   the public HTTPS reverse proxy, alongside `/api/*`. The association endpoint
   must be at the origin root, unauthenticated, and served without redirects.
   Do not cache token-bearing preview/landing responses or place them behind
   an interactive proxy login. Keep proxy access logs from recording raw tokens.
4. Build Android with the existing server URL property, for example:

   ```sh
   ./gradlew :app:assembleDebug -PAPI_BASE_URL=https://atlas.example.com/
   ```

   Replace the example with Atlas's real public HTTPS URL. The manifest host/path,
   generated invitations and parser all derive from this one property, including
   the configured port. No custom URL scheme or separate invite-domain setting is
   used. Plain HTTP development URLs continue to support the API but cannot
   generate accepted invitation links.
5. Install the APK, then verify domain association on a connected device:

   ```sh
   adb shell pm verify-app-links --re-verify com.sandesh.spliteasy
   adb shell pm get-app-links com.sandesh.spliteasy
   ```

   Test both a cold start and an already running app, signed-out continuation,
   fresh registration, an existing member, revoked/expired links and the web
   fallback. Link routing does not grant access; acceptance always revalidates
   the token and the bearer session on the backend.

The backend is served internally over HTTP behind the existing TLS reverse proxy;
no app-specific TLS implementation is added. Keep the app's public origin HTTPS.
The browser fallback has installation/reopen/paste instructions and does not
assume a Play Store listing or automatic deferred deep linking exists.

Android references: [App Link intent filters](https://developer.android.com/training/app-links/add-applinks),
[website association](https://developer.android.com/training/app-links/configure-assetlinks),
[verification](https://developer.android.com/training/app-links/verify-applinks).

### Shared groups in member profiles

`GET /api/profiles/{id}` also returns `sharedGroups` (id, name, currency) for the
intersection of the viewer's and profile user's current group memberships.
Private groups of either user are excluded. Results are ordered by group ID and
capped at 100; `sharedGroupsMore` indicates truncation. Friendship/profile access
rules remain unchanged. Friends-list responses omit these optional fields.
No database migration is required; older mobile clients ignore the extra fields.
