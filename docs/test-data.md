# Test data

| Source | Purpose |
|---|---|
| Flyway `V2__fraud_rules.sql` | Default rules and thresholds |
| `DataSeeder` | Users `admin`, `analyst`, `investigator`, `auditor`; with `SENTINELX_SEED_DEMO_DATA=true`, 12 accounts, 320 transactions over 30 days (fixed random seed), one suspicious device and up to 4 open cases |
| `testdata/invalid-accounts.json` | Invalid account payloads |
| `testdata/invalid-transactions.json` | Invalid transaction fields and expected codes |
| `testdata/forbidden-operations.json` | Role/endpoint matrix |
| `schemas/*.json` | Response contracts |

Tests create their own accounts (unique holder names, random account numbers, a new device per payment). All names and figures are fictional.

Secrets are never committed. `scripts/init-env.ps1` generates random `DB_PASSWORD`, `JWT_SECRET` and `SENTINELX_SEED_PASSWORD` into the git-ignored `.env`; CI generates its own per run. The seed password applies when the users are first created.

To reset local data: `.\scripts\stop-all.ps1`, delete `.localdb\data`, `.\scripts\start-all.ps1`.
