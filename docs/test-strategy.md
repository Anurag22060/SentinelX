# Test strategy

## Objective
Show that money cannot move when it should not, risky activity is detected and explained, only permitted roles act, and every sensitive action is traceable.

## Levels

| Level | Tooling | Focus |
|---|---|---|
| Unit | JUnit 5 (backend) | Rule boundaries, scoring, state machine, JWT |
| API | TestNG + REST Assured | Contract, validation, business rules, security, concurrency |
| Database | TestNG + JDBC | Persistence, rollback, ledger consistency, immutability |
| End-to-end | TestNG | Multi-step business journeys |
| Acceptance | Cucumber | Business-readable critical workflows |
| UI | Selenium | What only a browser can show: rendering, navigation, role-specific controls |

Most coverage sits at the API level because it is faster and more stable than the UI.

## Test design techniques
Boundary values (amount thresholds, velocity counts, risk bands), equivalence partitions (invalid payloads), decision tables (role matrix), state transitions (investigation workflow), concurrency and idempotency.

## Groups
`smoke` (is it alive and are the core paths working), `regression` (everything), `critical` (money, security), `negative`, `configuration` (mutates global settings, runs alone).

## Entry and exit criteria
Entry: application healthy, database migrated, demo users seeded.
Exit: no failed or skipped tests; failures are categorised in Allure as product defect, synchronisation, environment or test code.

## Out of scope
Load and performance testing, penetration testing, cross-browser runs in CI (Chrome only; Firefox and Edge are configurable but not verified), mobile layouts.

## Risks
The dashboard tests assume some existing activity (demo seeding on). Tests add data and do not clean up, because audit history is append-only; run them only against a disposable database.
