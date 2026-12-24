-- =============================================================================
-- Open Badges Platform — Audit Log & Email Delivery Tracking (HU-09/10/11/12/16)
-- =============================================================================

CREATE TABLE audit_logs (
    id               UUID                        NOT NULL,
    actor_account_id UUID,
    issuer_id        UUID,
    action           VARCHAR(64)                 NOT NULL,
    target_type      VARCHAR(64)                 NOT NULL,
    target_id        UUID                        NOT NULL,
    metadata_json    TEXT,
    created_at       TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_audit_logs PRIMARY KEY (id),
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_account_id) REFERENCES accounts (id) ON DELETE SET NULL,
    CONSTRAINT fk_audit_logs_issuer FOREIGN KEY (issuer_id) REFERENCES issuers (id) ON DELETE SET NULL
);

CREATE INDEX idx_audit_logs_issuer_created_at ON audit_logs (issuer_id, created_at DESC) WHERE issuer_id IS NOT NULL;
CREATE INDEX idx_audit_logs_target ON audit_logs (target_type, target_id, created_at DESC);

CREATE TABLE email_deliveries (
    id                  UUID                        NOT NULL,
    assertion_id        UUID                        NOT NULL,
    provider_message_id VARCHAR(255),
    recipient_email_hash VARCHAR(255)               NOT NULL,
    recipient_hint      VARCHAR(255),
    recipient_email_raw VARCHAR(255),
    status              VARCHAR(32)                 NOT NULL DEFAULT 'QUEUED',
    last_error          TEXT,
    attempt_count       INTEGER                     NOT NULL DEFAULT 0,
    last_attempt_at     TIMESTAMP(6) WITH TIME ZONE,
    created_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_email_deliveries PRIMARY KEY (id),
    CONSTRAINT uq_email_deliveries_assertion UNIQUE (assertion_id),
    CONSTRAINT chk_email_deliveries_status CHECK (status IN ('QUEUED', 'SENT', 'DELIVERED', 'BOUNCED', 'COMPLAINED', 'FAILED')),
    CONSTRAINT fk_email_deliveries_assertion FOREIGN KEY (assertion_id) REFERENCES assertions (id) ON DELETE CASCADE
);

CREATE INDEX idx_email_deliveries_provider_id ON email_deliveries (provider_message_id) WHERE provider_message_id IS NOT NULL;
CREATE INDEX idx_email_deliveries_status ON email_deliveries (status) WHERE status IN ('FAILED', 'BOUNCED');
