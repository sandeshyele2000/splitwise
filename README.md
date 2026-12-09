# Shared Expense

A shared expense backend built with Go and PostgreSQL. It supports user authentication, groups, expense splits, settlements, budgets, and analytics.

## Repository layout

```text
backend/             Go module, API, migrations, tests, Docker/Compose, and scripts
.github/workflows/   Backend CI checks
```

## Run the backend

```sh
cd backend
docker compose up --build
```

The API listens at `http://localhost:8080`. Open `http://localhost:8080/docs/` for interactive API documentation.

For local Go development, run checks and build from the same directory:

```sh
make check
make build
```

## Documentation

- [Backend setup, configuration, API usage, and container publishing](backend/README.md)
- [Analytics API contract](backend/docs/analytics.md)
- [Payment optimization contract](backend/docs/payment-optimization.md)
- [OpenAPI specification](backend/internal/apidocs/openapi.json)

The existing-PostgreSQL deployment is in [backend/compose.shared-postgres.yaml](backend/compose.shared-postgres.yaml). Compose project names are explicit to preserve the existing container and local volume names when running from the new directory.
