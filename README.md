# SentinelX

[![CI](https://github.com/Anurag22060/SentinelX/actions/workflows/ci.yml/badge.svg)](https://github.com/Anurag22060/SentinelX/actions/workflows/ci.yml)

**Intelligent Financial Fraud Detection & Risk Management Platform**

A portfolio project with a working fraud-monitoring application and an independent Java test automation framework for it.

> Everything is simulated. It connects to no bank, payment gateway or real financial system.

![Dashboard](docs/screenshots/02-dashboard.png)

## What it does

- Scores every transaction 0–100 with eight configurable rules and explains each point of the score.
- Approves, holds (FLAGGED) or blocks payments, keeping balances consistent under concurrent requests.
- Raises alerts and runs an investigation workflow with an append-only history.
- Freezes accounts, enforces four roles with JWT, and audits sensitive operations.
- Shows dashboards with date ranges, trends, risk distribution and security events, in dark and light themes.

## Stack

| Part | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.1, Spring Security, JPA/Hibernate, Flyway, PostgreSQL, OpenAPI |
| Frontend | React 19, TypeScript, Tailwind CSS 4, Recharts, React Router, Axios |
| Automation | Selenium 4, TestNG, Cucumber 7, REST Assured, JDBC, Allure |
| Delivery | Docker Compose, GitHub Actions |

## Run it (Windows, no Docker)

Needs JDK 21, Maven 3.9+, Node 22+ and Chrome. The first start downloads a portable PostgreSQL into `.localdb/`.

```powershell
.\scripts\start-all.ps1          # add -Rebuild after changing code
```

- Web app: http://localhost:5173
- API docs: http://localhost:8081/swagger-ui.html
- Users: `admin`, `analyst`, `investigator`, `auditor`. The generated password is `SENTINELX_SEED_PASSWORD` in `.env`.

Google sign-in is optional and off until you [configure it](docs/google-sign-in.md).

Stop with `.\scripts\stop-all.ps1`. Ports used: 5433 (database), 8081 (API), 5173 (web).

## Run it with Docker

Copy `.env.example` to `.env`, fill in the three empty secrets (JWT secret at least 32 characters), then:

```bash
docker compose up -d --build
```

This path has not been verified; see [CI/CD](docs/ci-cd.md).

## Test it

```powershell
mvn -f backend/pom.xml test                        # unit tests
.\scripts\run-tests.ps1                            # full regression, caches on E: or D:
mvn -f sentinelx-automation/pom.xml allure:report  # HTML report
```

Smoke, API-only and UI-only profiles are described in the [framework guide](docs/automation-framework.md).

## Status

| Item | State |
|---|---|
| Application and automation on Windows | Built and tested locally |
| GitHub Actions | CI passing: build, unit tests, API smoke and UI smoke. Full regression workflow not yet run |
| Docker | Written, never run (Docker not installed on the development machine) |
| Public deployment | Not deployed; `render.yaml` is provided |

## Documentation

- [Architecture](docs/architecture.md) and [database ER diagram](docs/database.md)
- [API reference](docs/api.md) ([OpenAPI](docs/openapi.json))
- [Automation framework](docs/automation-framework.md)
- [Test strategy](docs/test-strategy.md), [scenario matrix](docs/test-scenario-matrix.md), [test data](docs/test-data.md)
- [CI/CD and deployment](docs/ci-cd.md)

## Screenshots

| | |
|---|---|
| ![Explanation](docs/screenshots/04-transaction-explanation.png) | ![Investigation](docs/screenshots/06-investigation.png) |
| ![Alerts](docs/screenshots/05-fraud-alerts.png) | ![Rules](docs/screenshots/09-detection-rules.png) |
| ![Account](docs/screenshots/08-account-profile.png) | ![Light theme](docs/screenshots/10-dashboard-light.png) |
