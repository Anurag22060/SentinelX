# Automation framework (`sentinelx-automation`)

A standalone Maven project. It shares no code with the application and talks to it only over the browser, HTTP and JDBC.

## Layout (`src/test/java/com/sentinelx/automation`)

| Package | Contents |
|---|---|
| `config` | `Config`: system property → environment → `.env` → `config.properties` |
| `driver` | `DriverFactory` (Chrome, Firefox, Edge, remote grid), thread-local `DriverManager` |
| `pages`, `components` | Page objects and reusable sidebar, table, toast |
| `utils` | `Waits`, `TestData`, `JwtForger`, `Diagnostics` |
| `api`, `clients` | REST Assured specification and one client per API area |
| `models` | Request records and roles |
| `database` | Read-only JDBC access and named queries |
| `assertions` | Error-contract and JSON schema assertions |
| `listeners` | Logging, screenshots, retry |
| `base`, `tests` | TestNG tests: `api`, `ui`, `db`, `e2e` |
| `stepdefinitions`, `runners` | Cucumber with PicoContainer state sharing |
| `tools` | Documentation screenshot capture (not a test) |

Resources hold `features/`, `testdata/`, `schemas/`, `suites/` and `config/`.

## Running

The application must be running (see the README).

| Command (inside `sentinelx-automation`) | Runs |
|---|---|
| `mvn clean verify` | Full regression |
| `mvn clean verify -Psmoke` | Smoke: API and UI |
| `mvn clean verify -Papi` / `-Papi-smoke` | API, database and end-to-end only |
| `mvn clean verify -Pui` / `-Pui-smoke` | Browser tests only |
| `mvn allure:report` | HTML report in `target/site/allure-maven-plugin` |
| `mvn allure:serve` | Report served in your browser |

Useful switches: `-Dheadless=false`, `-Dbrowser=firefox`, `-Dselenium.url=...`, `-Dbase.url=...`, `-Dtags="@critical"` (Cucumber only).

## Behaviour

- **Synchronisation:** explicit waits only. No `Thread.sleep`, no implicit waits. Locators are `data-testid` attributes.
- **Isolation:** every test creates its own accounts and users, so tests run in parallel.
- **Shared settings:** tests that change rules are in the `configuration` group, which runs alone and restores what it changed.
- **Retry:** one retry, only for socket errors, a lost browser or a stale element. Assertion failures are never retried.
- **No duplicate execution:** TestNG suites and the Cucumber runner are separate Failsafe executions; `verify` fails the build if either failed.
- **Diagnostics:** Allure holds request/response attachments, screenshots of failed UI tests, environment details and failure categories. Logs go to `target/logs/automation.log`. The `Authorization` header is masked in console logs, but Allure HTTP attachments contain the short-lived test tokens: treat reports as internal.
