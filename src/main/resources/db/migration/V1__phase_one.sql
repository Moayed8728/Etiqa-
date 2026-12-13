CREATE TABLE app_users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    email VARCHAR(160) NOT NULL UNIQUE,
    display_name VARCHAR(100) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(30) NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL
);

CREATE TABLE insurance_policies (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    policy_number VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_policy_customer FOREIGN KEY (customer_id) REFERENCES app_users(id)
);
CREATE INDEX ix_policy_customer ON insurance_policies(customer_id, active);

CREATE TABLE payout_requests (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reference VARCHAR(40) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    policy_id BIGINT NOT NULL,
    payout_type VARCHAR(24) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    external_reference VARCHAR(80) NOT NULL,
    details VARCHAR(500) NOT NULL,
    status VARCHAR(24) NOT NULL,
    payment_reference VARCHAR(40) UNIQUE,
    completed_at TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_payout_customer FOREIGN KEY (customer_id) REFERENCES app_users(id),
    CONSTRAINT fk_payout_policy FOREIGN KEY (policy_id) REFERENCES insurance_policies(id),
    CONSTRAINT ck_payout_amount CHECK (amount > 0)
);
CREATE INDEX ix_payout_customer_created ON payout_requests(customer_id, created_at);
CREATE INDEX ix_payout_queue ON payout_requests(status, created_at);
CREATE INDEX ix_payout_customer_completed ON payout_requests(customer_id, status, completed_at);

CREATE TABLE supporting_documents (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payout_id BIGINT NOT NULL UNIQUE,
    filename VARCHAR(120) NOT NULL,
    media_type VARCHAR(40) NOT NULL,
    content LONGBLOB NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_document_payout FOREIGN KEY (payout_id) REFERENCES payout_requests(id)
);

CREATE TABLE payout_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payout_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL,
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_status_payout FOREIGN KEY (payout_id) REFERENCES payout_requests(id)
);
CREATE INDEX ix_status_payout ON payout_status_history(payout_id, id);

CREATE TABLE wallets (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL UNIQUE,
    balance DECIMAL(15,2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_wallet_customer FOREIGN KEY (customer_id) REFERENCES app_users(id),
    CONSTRAINT ck_wallet_balance CHECK (balance >= 0)
);

CREATE TABLE wallet_transactions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    payout_id BIGINT NOT NULL UNIQUE,
    reference VARCHAR(40) NOT NULL UNIQUE,
    amount DECIMAL(15,2) NOT NULL,
    balance_after DECIMAL(15,2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_transaction_wallet FOREIGN KEY (wallet_id) REFERENCES wallets(id),
    CONSTRAINT fk_transaction_payout FOREIGN KEY (payout_id) REFERENCES payout_requests(id),
    CONSTRAINT ck_transaction_amount CHECK (amount > 0)
);
CREATE INDEX ix_transaction_wallet ON wallet_transactions(wallet_id, created_at);

CREATE TABLE approvals (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payout_id BIGINT NOT NULL UNIQUE,
    reviewer_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_approval_payout FOREIGN KEY (payout_id) REFERENCES payout_requests(id),
    CONSTRAINT fk_approval_reviewer FOREIGN KEY (reviewer_id) REFERENCES app_users(id)
);

CREATE TABLE compliance_reports (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payout_id BIGINT NOT NULL UNIQUE,
    reviewer_id BIGINT NOT NULL,
    reference VARCHAR(40) NOT NULL UNIQUE,
    outcome VARCHAR(20) NOT NULL,
    reasons VARCHAR(500) NOT NULL,
    daily_total DECIMAL(16,2) NOT NULL,
    monthly_total DECIMAL(16,2) NOT NULL,
    daily_limit DECIMAL(15,2) NOT NULL,
    monthly_limit DECIMAL(15,2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_report_payout FOREIGN KEY (payout_id) REFERENCES payout_requests(id),
    CONSTRAINT fk_report_reviewer FOREIGN KEY (reviewer_id) REFERENCES app_users(id)
);
CREATE INDEX ix_report_outcome ON compliance_reports(outcome, created_at);

CREATE TABLE demo_sanctions (
    customer_id BIGINT NOT NULL PRIMARY KEY,
    CONSTRAINT fk_sanction_customer FOREIGN KEY (customer_id) REFERENCES app_users(id)
);

CREATE TABLE audit_events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payout_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    action VARCHAR(40) NOT NULL,
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_audit_payout FOREIGN KEY (payout_id) REFERENCES payout_requests(id),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES app_users(id)
);
CREATE INDEX ix_audit_payout ON audit_events(payout_id, id);
