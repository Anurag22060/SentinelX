# Database

Schema: `backend/src/main/resources/db/migration`. Hibernate runs in `validate` mode; only Flyway changes the schema.

```mermaid
erDiagram
    accounts ||--o{ transactions : has
    accounts ||--o{ fraud_alerts : has
    transactions ||--o{ transaction_rule_hits : explains
    transactions ||--o| fraud_alerts : raises
    fraud_alerts ||--o| investigations : "investigated by"
    investigations ||--o{ investigation_events : records

    users {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar role
        boolean enabled
    }
    accounts {
        bigint id PK
        varchar account_number UK
        numeric balance
        numeric held_amount
        numeric single_txn_limit
        numeric daily_limit
        char home_country
        varchar status
        int risk_score
    }
    transactions {
        bigint id PK
        varchar reference UK
        bigint account_id FK
        numeric amount
        varchar status
        int risk_score
        varchar idempotency_key UK
        timestamptz occurred_at
    }
    transaction_rule_hits {
        bigint transaction_id FK
        varchar rule_code
        int score
        varchar explanation
    }
    fraud_alerts {
        bigint id PK
        bigint transaction_id FK
        bigint account_id FK
        varchar status
        int risk_score
    }
    investigations {
        bigint id PK
        bigint alert_id FK
        varchar status
        varchar priority
        varchar assignee
    }
    investigation_events {
        bigint id PK
        bigint investigation_id FK
        varchar type
        varchar actor
    }
    fraud_rules {
        varchar code PK
        boolean enabled
        int weight
        numeric threshold
        int window_seconds
    }
    fraud_settings {
        int id PK
        int flag_threshold
        int block_threshold
    }
    suspicious_devices {
        varchar device_id PK
        varchar reason
    }
    audit_logs {
        bigint id PK
        varchar actor
        varchar action
        varchar entity_type
        varchar entity_id
    }
```

Actors are stored by username (users are deactivated, never deleted). Check constraints keep `balance >= 0`, `0 <= held_amount <= balance` and scores within 0–100.
