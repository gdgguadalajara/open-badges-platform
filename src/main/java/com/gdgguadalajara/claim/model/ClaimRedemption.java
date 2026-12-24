package com.gdgguadalajara.claim.model;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.assertion.model.Assertion;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "claim_redemptions", uniqueConstraints = {
        @UniqueConstraint(name = "uq_claim_redemptions_campaign_account", columnNames = { "campaign_id", "account_id" })
})
public class ClaimRedemption extends PanacheEntityBase {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false, updatable = false)
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id", nullable = false)
    public ClaimCampaign campaign;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    public Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assertion_id", nullable = false)
    public Assertion assertion;

    @CreationTimestamp
    @Column(name = "claimed_at", nullable = false, updatable = false)
    public Instant claimedAt;
}
