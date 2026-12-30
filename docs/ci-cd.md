# CI/CD

> These workflows have been checked for YAML syntax only. They have **not** run on GitHub, because the project has no remote repository yet.

| Workflow | Trigger | Jobs |
|---|---|---|
| `ci.yml` | push to `main`, pull request | backend build + unit tests, automation compile, frontend build → API smoke and UI smoke |
| `regression.yml` | nightly, manual | full regression; full regression inside Docker Compose |
| `test-suite.yml` | reusable | starts PostgreSQL, API and web app; runs one Maven profile; uploads the Allure report, screenshots and logs |

No repository secrets are needed for testing: each run generates throwaway values.

## Docker

```
docker compose up -d --build
docker compose --profile test run --build --rm tests
docker compose --profile test down -v
```

Docker was not available on the development machine, so the Dockerfiles and compose file are **unverified**.

## Deployment (not performed)

`render.yaml` describes a free-tier Render deployment: PostgreSQL, the API as a Docker service and the SPA as a static site.

1. Push the repository to GitHub.
2. In Render, create a Blueprint from it.
3. Set `DB_URL` (`jdbc:postgresql://<internal host>:5432/sentinelx`), `SENTINELX_SEED_PASSWORD`, `CORS_ORIGINS` (the web URL) and `VITE_API_URL` (the API URL).
4. Redeploy the static site after setting `VITE_API_URL`; it is baked in at build time.

Free services sleep when idle and free databases expire, so check Render's current limits. Do not point the test suite at a shared deployment: it creates data and changes rules.
