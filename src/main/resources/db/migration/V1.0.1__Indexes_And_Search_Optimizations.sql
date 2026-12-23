-- =============================================================================
-- Open Badges Platform — Indexes, Search Optimizations (pg_trgm) & Data Hygiene
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Normalize existing emails defensively before enforcing lowercase constraints
UPDATE accounts
SET email = LOWER(TRIM(email))
WHERE email IS NOT NULL AND email <> LOWER(TRIM(email));

UPDATE linked_emails
SET email = LOWER(TRIM(email))
WHERE email <> LOWER(TRIM(email));

ALTER TABLE accounts
    ADD CONSTRAINT chk_accounts_email_lowercase
    CHECK (email IS NULL OR email = LOWER(email));

ALTER TABLE linked_emails
    ADD CONSTRAINT chk_linked_emails_email_lowercase
    CHECK (email = LOWER(email));

-- Enforce uniqueness for verified linked emails and accelerate LinkEmail / ConfirmLinkedEmail lookups
CREATE UNIQUE INDEX uq_linked_emails_verified_email
    ON linked_emails (LOWER(email))
    WHERE verified = TRUE;

-- Assertions: accelerate issuer recipient listings, date ranges, and analytics
CREATE INDEX idx_assertions_badge_issued_on
    ON assertions (badge_class_id, issued_on DESC);

CREATE INDEX idx_assertions_badge_account
    ON assertions (badge_class_id, account_id)
    WHERE account_id IS NOT NULL;

-- Assertions: replace single-column account index with ordered composite index for ListMyAssertions
DROP INDEX IF EXISTS idx_assertions_account_id;
CREATE INDEX idx_assertions_account_issued_on
    ON assertions (account_id, issued_on DESC)
    WHERE account_id IS NOT NULL;

-- Assertions: dedicated partial index for public profile (/u/{accountUuid})
CREATE INDEX idx_assertions_public_profile
    ON assertions (account_id, issued_on DESC)
    WHERE account_id IS NOT NULL AND is_public = TRUE AND is_revoked = FALSE;

-- Issuers: accelerate alphabetical sorting in /api/v2/issuers?sort=name
CREATE INDEX idx_issuers_name_lower
    ON issuers (LOWER(name));

-- Trigram GIN indexes for fast case-insensitive substring searches (LIKE '%query%')
CREATE INDEX idx_accounts_full_name_trgm
    ON accounts USING GIN (LOWER(full_name) gin_trgm_ops);

CREATE INDEX idx_accounts_email_trgm
    ON accounts USING GIN (LOWER(email) gin_trgm_ops)
    WHERE email IS NOT NULL;

CREATE INDEX idx_issuers_name_trgm
    ON issuers USING GIN (LOWER(name) gin_trgm_ops);

CREATE INDEX idx_badge_classes_name_trgm
    ON badge_classes USING GIN (LOWER(name) gin_trgm_ops);
