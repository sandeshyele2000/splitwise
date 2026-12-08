# Embedded API documentation

`openapi.json` is the OpenAPI 3.0.4 contract for the HTTP API. Update it when adding or changing routes, payloads, permissions, or responses. The route coverage test detects missing and obsolete operations.

Swagger UI 5.36.0 is vendored from the official `swagger-ui-dist` npm package. Its Apache 2.0 license and upstream notices are included in `static/LICENSE`, `static/NOTICE`, and `static/swagger-ui-bundle.js.LICENSE.txt` so they also ship in the API binary. Only the bundle and stylesheet are needed; no frontend build or CDN is required.

Source: https://registry.npmjs.org/swagger-ui-dist/-/swagger-ui-dist-5.36.0.tgz

Tarball integrity (SHA-512, base64):

```text
Lt6/Kb0gXmLdiabLhvso4VdJP9V7qJWB0zh0gzeXUV3+CMOTzMmvpJRSXN7EAjfwixwmoi9ezDbLHiexC7lA9A==
```

To update Swagger UI, obtain a pinned official package version, verify its registry integrity, and replace the vendored bundle, CSS, license, and notices. Keep the local `index.html` and `swagger-initializer.js`.

The initializer loads `openapi.json` relative to the visible documentation URL and sets the server to its parent directory. This supports direct hosting and reverse proxies that strip a prefix. The UI never sends the specification to an external validator and does not persist bearer tokens across page reloads.
