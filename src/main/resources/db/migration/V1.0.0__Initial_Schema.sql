-- =============================================================================
-- Open Badges Platform — Initial Schema (PostgreSQL, snake_case, UUIDv7 PKs)
-- =============================================================================

CREATE TABLE accounts (
    id             UUID                     NOT NULL,
    email          VARCHAR(255),
    full_name      VARCHAR(255)             NOT NULL,
    is_super_admin BOOLEAN                  NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_accounts PRIMARY KEY (id),
    CONSTRAINT uq_accounts_email UNIQUE (email)
);

CREATE TABLE linked_emails (
    id                UUID                     NOT NULL,
    account_id        UUID                     NOT NULL,
    email             VARCHAR(255)             NOT NULL,
    verified          BOOLEAN                  NOT NULL DEFAULT FALSE,
    verification_code VARCHAR(255),
    expires_at        TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_linked_emails PRIMARY KEY (id),
    CONSTRAINT fk_linked_emails_account FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE CASCADE
);

CREATE INDEX idx_linked_emails_account_id ON linked_emails (account_id);
CREATE INDEX idx_linked_emails_verification_code ON linked_emails (verification_code) WHERE verification_code IS NOT NULL;
CREATE INDEX idx_linked_emails_unverified_expires_at ON linked_emails (expires_at) WHERE verified = FALSE;

CREATE TABLE images (
    id           UUID                     NOT NULL,
    content_type VARCHAR(255)             NOT NULL,
    data         BYTEA                    NOT NULL,
    created_at   TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_images PRIMARY KEY (id)
);

CREATE TABLE issuers (
    id           UUID                     NOT NULL,
    name         VARCHAR(255)             NOT NULL,
    description  TEXT                     NOT NULL,
    url          VARCHAR(255)             NOT NULL,
    email        VARCHAR(255)             NOT NULL,
    logo_url     VARCHAR(255)             NOT NULL,
    json_payload TEXT,
    created_at   TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_issuers PRIMARY KEY (id)
);

CREATE TABLE issuer_members (
    id         UUID                     NOT NULL,
    issuer_id  UUID                     NOT NULL,
    account_id UUID                     NOT NULL,
    role       VARCHAR(32)              NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_issuer_members PRIMARY KEY (id),
    CONSTRAINT uq_issuer_members_issuer_account UNIQUE (issuer_id, account_id),
    CONSTRAINT chk_issuer_members_role CHECK (role IN ('OWNER', 'ADMIN')),
    CONSTRAINT fk_issuer_members_issuer FOREIGN KEY (issuer_id) REFERENCES issuers (id) ON DELETE CASCADE,
    CONSTRAINT fk_issuer_members_account FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE CASCADE
);

CREATE INDEX idx_issuer_members_account_id ON issuer_members (account_id);

CREATE TABLE badge_classes (
    id           UUID                     NOT NULL,
    issuer_id    UUID                     NOT NULL,
    image_id     UUID,
    name         VARCHAR(255)             NOT NULL,
    description  TEXT                     NOT NULL,
    criteria_md  TEXT,
    json_payload TEXT,
    created_at   TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_badge_classes PRIMARY KEY (id),
    CONSTRAINT fk_badge_classes_issuer FOREIGN KEY (issuer_id) REFERENCES issuers (id) ON DELETE RESTRICT,
    CONSTRAINT fk_badge_classes_image FOREIGN KEY (image_id) REFERENCES images (id) ON DELETE SET NULL
);

CREATE INDEX idx_badge_classes_issuer_created_at ON badge_classes (issuer_id, created_at DESC);

CREATE TABLE assertions (
    id                UUID                     NOT NULL,
    badge_class_id    UUID                     NOT NULL,
    account_id        UUID,
    recipient_email   VARCHAR(255)             NOT NULL,
    json_payload      TEXT,
    html_payload      TEXT,
    is_public         BOOLEAN                  NOT NULL DEFAULT FALSE,
    is_revoked        BOOLEAN                  NOT NULL DEFAULT FALSE,
    revocation_reason VARCHAR(255),
    evidence          VARCHAR(255),
    issued_on         TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_assertions PRIMARY KEY (id),
    CONSTRAINT uq_assertions_badge_recipient UNIQUE (badge_class_id, recipient_email),
    CONSTRAINT fk_assertions_badge_class FOREIGN KEY (badge_class_id) REFERENCES badge_classes (id) ON DELETE RESTRICT,
    CONSTRAINT fk_assertions_account FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE SET NULL
);

CREATE INDEX idx_assertions_account_id ON assertions (account_id) WHERE account_id IS NOT NULL;
CREATE INDEX idx_assertions_unclaimed_recipient ON assertions (recipient_email) WHERE account_id IS NULL;
CREATE INDEX idx_assertions_badge_revoked ON assertions (badge_class_id) WHERE is_revoked = TRUE;
