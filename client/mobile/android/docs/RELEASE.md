# Android release builds

CI builds an unsigned release bundle against a non-production fixture URL. It
checks packaging, not deployment readiness or a signed build on a device.

PopKit resolves from Maven Central by default. Its pinned version is `popkit` in
`gradle/libs.versions.toml`; update that value to adopt a new published release.
To develop PopKit locally, pass `-PuseLocalPopKit=true` for a sibling checkout or
`-PpopkitSourceDir=/path/to/popkit` for another checkout. Set
`-PuseLocalPopKit=false` to force the published dependency when a local-source
override is configured in user Gradle properties. CI uses the published package.

The tracked `API_BASE_URL` targets the local Android emulator. Keep private
development endpoints in `~/.gradle/gradle.properties` or pass `-PAPI_BASE_URL=...`
for a specific build. User Gradle properties override the tracked emulator value;
command-line properties override both. Never commit a private endpoint.

For a release, provide a secure upload keystore and all four environment
variables below through your local secret manager or CI secret store. The file
path must point to an existing keystore; do not commit the file or passwords.

- `SPLITEASY_KEYSTORE_FILE`: absolute keystore path
- `SPLITEASY_KEYSTORE_PASSWORD`: keystore password
- `SPLITEASY_KEY_ALIAS`: upload key alias
- `SPLITEASY_KEY_PASSWORD`: upload key password

Build with `./gradlew :app:bundleRelease -PAPI_BASE_URL=https://your-domain/`
from `client/mobile/android`. Specify the actual HTTPS API origin and base path.
Partial signing configuration fails the build; no signing variables produces an
unsigned bundle for build verification. Protect build caches and artifacts as
appropriate for the environment, and verify the signed bundle and release
certificate before distribution. Follow the invitation deployment instructions
in `backend/docs/INVITATIONS.md` for the matching app-link certificate and domain.
A real signed build and device smoke test remain release responsibilities.
