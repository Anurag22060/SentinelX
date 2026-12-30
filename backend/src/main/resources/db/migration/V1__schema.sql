CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    full_name     VARCHAR(100) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(30)  NOT NULL CHECK (role IN ('ADMIN','FRAUD_ANALYST','INVESTIGATOR','AUDITOR')),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE accounts (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_number   VARCHAR(20)   NOT NULL UNIQUE,
    holder_name      VARCHAR(100)  NOT NULL,
    currency         CHAR(3)       NOT NULL,
    balance          NUMERIC(16,2) NOT NULL CHECK (balance >= 0),
    held_amount      NUMERIC(16,2) NOT NULL DEFAULT 0 CHECK (held_amount >= 0),
    single_txn_limit NUMERIC(16,2) NOT NULL CHECK (single_txn_limit > 0),
    daily_limit      NUMERIC(16,2) NOT NULL CHECK (daily_limit > 0),
    home_country     CHAR(2)       NOT NULL,
    status           VARCHAR(10)   NOT NULL CHECK (status IN ('ACTIVE','FROZEN','CLOSED')),
    status_reason    VARCHAR(255),
    risk_score       INT           NOT NULL DEFAULT 0 CHECK (risk_score BETWEEN 0 AND 100),
    created_at       TIMESTAMPTZ   NOT NULL,
    CONSTRAINT chk_held CHECK (held_amount <= balance)
);

CREATE TABLE transactions (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reference       VARCHAR(24)   NOT NULL UNIQUE,
    account_id      BIGINT        NOT NULL REFERENCES accounts(id),
    amount          NUMERIC(16,2) NOT NULL CHECK (amount > 0),
    currency        CHAR(3)       NOT NULL,
    type            VARCHAR(12)   NOT NULL,
    merchant        VARCHAR(100)  NOT NULL,
    country         CHAR(2)       NOT NULL,
    city            VARCHAR(80),
    device_id       VARCHAR(80)   NOT NULL,
    device_info     VARCHAR(200),
    occurred_at     TIMESTAMPTZ   NOT NULL,
    status          VARCHAR(10)   NOT NULL CHECK (status IN ('APPROVED','FLAGGED','BLOCKED','REJECTED','FAILED')),
    failure_reason  VARCHAR(40),
    risk_score      INT           NOT NULL CHECK (risk_score BETWEEN 0 AND 100),
    cleared         BOOLEAN       NOT NULL DEFAULT FALSE,
    idempotency_key VARCHAR(100) UNIQUE,
    request_hash    VARCHAR(64),
    created_by      VARCHAR(50)   NOT NULL,
    decided_by      VARCHAR(50),
    decided_at      TIMESTAMPTZ,
    decision_note   VARCHAR(500)
);
CREATE INDEX ix_txn_account_time ON transactions (account_id, occurred_at DESC);
CREATE INDEX ix_txn_time ON transactions (occurred_at DESC);
CREATE INDEX ix_txn_status ON transactions (status);

CREATE TABLE transaction_rule_hits (
    transaction_id BIGINT       NOT NULL REFERENCES transactions(id) ON DELETE CASCADE,
    rule_code      VARCHAR(40)  NOT NULL,
    rule_name      VARCHAR(100) NOT NULL,
    score          INT          NOT NULL,
    explanation    VARCHAR(500) NOT NULL
);
CREATE INDEX ix_hits_txn ON transaction_rule_hits (transaction_id);

CREATE TABLE fraud_rules (
    code           VARCHAR(40)  PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    description    VARCHAR(300) NOT NULL,
    enabled        BOOLEAN      NOT NULL,
    weight         INT          NOT NULL CHECK (weight BETWEEN 1 AND 100),
    threshold      NUMERIC(16,2),
    window_seconds INT
);

CREATE TABLE fraud_settings (
    id              INT PRIMARY KEY CHECK (id = 1),
    flag_threshold  INT NOT NULL CHECK (flag_threshold BETWEEN 1 AND 100),
    block_threshold INT NOT NULL CHECK (block_threshold BETWEEN 1 AND 100),
    CHECK (flag_threshold < block_threshold)
);

CREATE TABLE suspicious_devices (
    device_id  VARCHAR(80)  PRIMARY KEY,
    reason     VARCHAR(255) NOT NULL,
    added_by   VARCHAR(50)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE TABLE fraud_alerts (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reference      VARCHAR(24)  NOT NULL UNIQUE,
    transaction_id BIGINT       NOT NULL UNIQUE REFERENCES transactions(id),
    account_id     BIGINT       NOT NULL REFERENCES accounts(id),
    risk_score     INT          NOT NULL,
    status         VARCHAR(16)  NOT NULL CHECK (status IN ('OPEN','INVESTIGATING','CONFIRMED_FRAUD','FALSE_POSITIVE','RESOLVED')),
    summary        VARCHAR(1000) NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL,
    resolved_at    TIMESTAMPTZ
);

CREATE TABLE investigations (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reference  VARCHAR(24) NOT NULL UNIQUE,
    alert_id   BIGINT      NOT NULL UNIQUE REFERENCES fraud_alerts(id),
    status     VARCHAR(20) NOT NULL CHECK (status IN ('OPEN','UNDER_INVESTIGATION','CONFIRMED_FRAUD','FALSE_POSITIVE','CLOSED')),
    priority   VARCHAR(10) NOT NULL CHECK (priority IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    assignee   VARCHAR(50),
    created_by VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    closed_at  TIMESTAMPTZ
);

-- Investigation history: notes and every state change.
CREATE TABLE investigation_events (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    investigation_id BIGINT        NOT NULL REFERENCES investigations(id),
    type             VARCHAR(20)   NOT NULL,
    detail           VARCHAR(2000) NOT NULL,
    actor            VARCHAR(50)   NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL
);
CREATE INDEX ix_inv_events ON investigation_events (investigation_id, id);

CREATE TABLE audit_logs (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor       VARCHAR(50)   NOT NULL,
    action      VARCHAR(50)   NOT NULL,
    entity_type VARCHAR(30)   NOT NULL,
    entity_id   VARCHAR(80)   NOT NULL,
    detail      VARCHAR(1000),
    created_at  TIMESTAMPTZ   NOT NULL
);
CREATE INDEX ix_audit_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX ix_audit_time ON audit_logs (created_at DESC);

-- Audit trail and investigation history are append-only.
CREATE FUNCTION forbid_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% is append-only', TG_TABLE_NAME;
END $$;
CREATE TRIGGER audit_logs_immutable BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW EXECUTE FUNCTION forbid_change();
CREATE TRIGGER investigation_events_immutable BEFORE UPDATE OR DELETE ON investigation_events
    FOR EACH ROW EXECUTE FUNCTION forbid_change();
