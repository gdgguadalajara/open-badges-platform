-- =============================================================================
-- Open Badges Platform — QR Claim Campaigns for Massive Events (HU-13/14/15)
-- =============================================================================

CREATE TABLE claim_campaigns (
    id                     UUID                        NOT NULL,
    badge_class_id         UUID                        NOT NULL,
    code                   VARCHAR(64)                 NOT NULL,
    title                  VARCHAR(255)                NOT NULL,
    is_active              BOOLEAN                     NOT NULL DEFAULT TRUE,
    max_claims             INTEGER,
    current_claims         INTEGER                     NOT NULL DEFAULT 0,
    starts_at              TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    expires_at             TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    rotating_token_enabled BOOLEAN                     NOT NULL DEFAULT FALSE,
    rotating_secret        VARCHAR(128)                NOT NULL,
    created_at             TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_claim_campaigns PRIMARY KEY (id),
    CONSTRAINT uq_claim_campaigns_code UNIQUE (code),
    CONSTRAINT chk_claim_campaigns_dates CHECK (expires_at > starts_at),
    CONSTRAINT chk_claim_campaigns_claims CHECK (current_claims >= 0 AND (max_claims IS NULL OR max_claims > 0)),
    CONSTRAINT fk_claim_campaigns_badge_class FOREIGN KEY (badge_class_id) REFERENCES badge_classes (id) ON DELETE CASCADE
);

CREATE INDEX idx_claim_campaigns_badge_created ON claim_campaigns (badge_class_id, created_at DESC);

CREATE TABLE claim_redemptions (
    id           UUID                        NOT NULL,
    campaign_id  UUID                        NOT NULL,
    account_id   UUID                        NOT NULL,
    assertion_id UUID                        NOT NULL,
    claimed_at   TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_claim_redemptions PRIMARY KEY (id),
    CONSTRAINT uq_claim_redemptions_campaign_account UNIQUE (campaign_id, account_id),
    CONSTRAINT fk_claim_redemptions_campaign FOREIGN KEY (campaign_id) REFERENCES claim_campaigns (id) ON DELETE CASCADE,
    CONSTRAINT fk_claim_redemptions_account FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE CASCADE,
    CONSTRAINT fk_claim_redemptions_assertion FOREIGN KEY (assertion_id) REFERENCES assertions (id) ON DELETE CASCADE
);

CREATE INDEX idx_claim_redemptions_account ON claim_redemptions (account_id);
