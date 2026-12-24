-- =============================================================================
-- Open Badges Platform — Pending Organization Member Invitations (HU-17)
-- =============================================================================

CREATE TABLE pending_memberships (
    id         UUID                        NOT NULL,
    issuer_id  UUID                        NOT NULL,
    email      VARCHAR(255)                NOT NULL,
    role       VARCHAR(32)                 NOT NULL,
    expires_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_pending_memberships PRIMARY KEY (id),
    CONSTRAINT uq_pending_memberships_issuer_email UNIQUE (issuer_id, email),
    CONSTRAINT chk_pending_memberships_role CHECK (role IN ('OWNER', 'ADMIN')),
    CONSTRAINT chk_pending_memberships_email_lower CHECK (email = LOWER(email)),
    CONSTRAINT fk_pending_memberships_issuer FOREIGN KEY (issuer_id) REFERENCES issuers (id) ON DELETE CASCADE
);

CREATE INDEX idx_pending_memberships_email ON pending_memberships (email);
CREATE INDEX idx_pending_memberships_expires_at ON pending_memberships (expires_at);
