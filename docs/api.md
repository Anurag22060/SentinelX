# API reference

Generated from the running application. Full schemas: [openapi.json](openapi.json); interactive UI: `http://localhost:8081/swagger-ui.html`.

All endpoints except `/api/auth/login`, `/api/auth/google` and `/api/auth/config` need `Authorization: Bearer <token>`.

## User management

| Method | Path |
|---|---|
| PUT | `/api/users/{id}` |
| DELETE | `/api/users/{id}` |
| GET | `/api/users` |
| POST | `/api/users` |
| GET | `/api/users/assignees` |

## Fraud detection configuration

| Method | Path |
|---|---|
| GET | `/api/fraud/settings` |
| PUT | `/api/fraud/settings` |
| PUT | `/api/fraud/rules/{code}` |
| GET | `/api/fraud/devices` |
| POST | `/api/fraud/devices` |
| GET | `/api/fraud/rules` |
| DELETE | `/api/fraud/devices/{deviceId}` |

## Accounts

| Method | Path |
|---|---|
| GET | `/api/accounts/{number}` |
| PUT | `/api/accounts/{number}` |
| DELETE | `/api/accounts/{number}` |
| GET | `/api/accounts` |
| POST | `/api/accounts` |
| POST | `/api/accounts/{number}/unfreeze` |
| POST | `/api/accounts/{number}/freeze` |

## Transactions

| Method | Path |
|---|---|
| GET | `/api/transactions` |
| POST | `/api/transactions` |
| POST | `/api/transactions/batch` |
| PATCH | `/api/transactions/{reference}/reject` |
| PATCH | `/api/transactions/{reference}/approve` |
| GET | `/api/transactions/{reference}` |

## Alerts and investigations

| Method | Path |
|---|---|
| GET | `/api/investigations` |
| POST | `/api/investigations` |
| POST | `/api/investigations/{reference}/notes` |
| PATCH | `/api/investigations/{reference}/status` |
| PATCH | `/api/investigations/{reference}/priority` |
| PATCH | `/api/investigations/{reference}/assignee` |
| GET | `/api/investigations/{reference}` |
| GET | `/api/alerts` |
| GET | `/api/alerts/{reference}` |

## Authentication

| Method | Path |
|---|---|
| POST | `/api/auth/google` |
| GET | `/api/auth/config` |
| POST | `/api/auth/login` |
| GET | `/api/auth/me` |

## Analytics and audit

| Method | Path |
|---|---|
| GET | `/api/audit-logs` |
| GET | `/api/analytics/trends` |
| GET | `/api/analytics/summary` |
| GET | `/api/analytics/security-events` |
| GET | `/api/analytics/risk-distribution` |

## Who may do what

| Operation | Admin | Fraud Analyst | Investigator | Auditor |
|---|:-:|:-:|:-:|:-:|
| Read transactions, accounts, alerts, cases, analytics | ✓ | ✓ | ✓ | ✓ |
| Create transaction or account, approve/reject, freeze/unfreeze | ✓ | ✓ | | |
| Close (delete) an account | ✓ | | | |
| Open case, add note, set priority | ✓ | ✓ | ✓ | |
| Assign investigator | ✓ | ✓ | self only | |
| Confirm fraud / false positive | ✓ | | ✓ | |
| Manage suspicious devices | ✓ | ✓ | | |
| Change rules and thresholds, manage users | ✓ | | | |
| Read audit log | ✓ | | | ✓ |

## Conventions

- **Errors:** `{timestamp, status, code, message, path, fieldErrors[]}`. `code` is stable and is what tests assert on.
- **Pagination:** `page` (from 0) and `size` (maximum 100); responses carry `totalElements` and `totalPages`.
- **Idempotency:** `Idempotency-Key` on `POST /api/transactions`. A replay returns 200 with `Idempotent-Replayed: true`; the same key with another payload returns 409.
- **Refused transactions** (frozen or closed account, insufficient funds) are stored as `FAILED` and answered with 422.
- **Batch:** `POST /api/transactions/batch` is all-or-nothing.
