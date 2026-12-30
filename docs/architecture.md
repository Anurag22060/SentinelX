# Architecture

```mermaid
flowchart LR
    subgraph Client
        UI["React + TypeScript SPA<br/>Tailwind, Recharts"]
    end
    subgraph API["Spring Boot 4 API (Java 21)"]
        SEC["JWT filter + method security"]
        CTL["Controllers (DTOs only)"]
        SVC["Services (transaction boundaries)"]
        ENG["Fraud engine<br/>8 detectors"]
        REPO["Spring Data repositories"]
    end
    DB[("PostgreSQL<br/>Flyway migrations")]
    AUTO["sentinelx-automation<br/>(separate Maven module)"]

    UI -- "REST /api" --> SEC --> CTL --> SVC --> REPO --> DB
    SVC --> ENG
    AUTO -- Selenium --> UI
    AUTO -- "REST Assured" --> SEC
    AUTO -- "JDBC (read only)" --> DB
```

## Layers (`backend/src/main/java/com/sentinelx`)

| Package | Responsibility |
|---|---|
| `controller` | HTTP mapping, validation, role checks |
| `service` | Business rules and transactions |
| `fraud` | Pure detection logic, unit-testable without Spring or a database |
| `repository` | Data access, row locking |
| `entity` / `dto` / `mapper` | Entities never leave the service layer |
| `security` | JWT issue/verify, filter, 401/403 bodies |
| `exception` | One error format for every failure |
| `config` | OpenAPI, demo data seeding |

## Scoring a transaction

```mermaid
sequenceDiagram
    participant C as Client
    participant S as TransactionService
    participant D as PostgreSQL
    participant E as FraudEngine
    C->>S: POST /api/transactions (Idempotency-Key)
    S->>D: SELECT account FOR UPDATE
    S->>D: look up idempotency key
    alt account frozen or funds insufficient
        S->>D: store FAILED + audit
        S-->>C: 422
    else
        S->>E: context + enabled rules
        E->>D: history queries (only for enabled rules)
        E-->>S: score 0-100 + explanations
        S->>D: transaction, rule hits, balance/hold, alert, audit
        S-->>C: 201 APPROVED / FLAGGED / BLOCKED
    end
```

## Design decisions

- **Pessimistic account lock.** Concurrent requests on one account are serialised, so balances cannot be overdrawn and idempotency checks cannot race.
- **Holds for FLAGGED debits.** Funds are reserved (`held_amount`) until an analyst or investigator decides. BLOCKED never moves funds.
- **Configurable rules.** Weight, threshold, window and on/off live in `fraud_rules`; flag/block cut-offs in `fraud_settings`. Adding a *new kind* of rule needs a `Detector` class and a migration row.
- **Server-side timestamps.** Clients cannot back-date a transaction to dodge velocity rules.
- **Append-only history.** Database triggers reject updates and deletes on `audit_logs` and `investigation_events`.
- **Explicit state machine.** `OPEN → UNDER_INVESTIGATION → CONFIRMED_FRAUD | FALSE_POSITIVE → CLOSED`. Confirmed fraud rejects a held payment and freezes the account.

## Detection rules

| Code | Default weight | Fires when |
|---|---|---|
| HIGH_AMOUNT | 60 | amount ≥ 10,000 |
| SUSPICIOUS_DEVICE | 40 | device is on the deny list |
| VELOCITY_WINDOW | 35 | more than 4 transactions in 10 minutes |
| RAPID_FIRE | 30 | 2 or more earlier transactions within 60 seconds |
| UNUSUAL_LOCATION | 30 | foreign country never used before |
| REPEATED_FAILURES | 30 | 3 or more failures in 30 minutes |
| UNUSUAL_ACTIVITY | 30 | amount > 5 × recent average (needs 3 samples) |
| LIMIT_BREACH | 30 | single or rolling 24h limit exceeded |

The score is the sum of fired weights, capped at 100. Flag at 60, block at 80. Bands: 0–29 Low, 30–59 Medium, 60–79 High, 80–100 Critical.

## Known limitations

- No login rate limiting or account lockout, and no refresh tokens.
- The token is held in `sessionStorage`, which script injection could read; an HttpOnly cookie would be the hardening step.
- One currency per account; no FX conversion. Dashboard totals add amounts without converting them.
- Dashboard aggregation runs in the application, which suits demo volumes, not millions of rows.
