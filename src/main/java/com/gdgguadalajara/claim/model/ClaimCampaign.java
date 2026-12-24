package com.gdgguadalajara.claim.model;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.gdgguadalajara.badgeclass.model.BadgeClass;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "claim_campaigns")
public class ClaimCampaign extends PanacheEntityBase {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false, updatable = false)
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "badge_class_id", nullable = false)
    public BadgeClass badgeClass;

    @Column(name = "code", nullable = false, unique = true, length = 64)
    public String code;

    @Column(name = "title", nullable = false)
    public String title;

    @Column(name = "is_active", nullable = false)
    public Boolean isActive = true;

    @Column(name = "max_claims")
    public Integer maxClaims;

    @Column(name = "current_claims", nullable = false)
    public int currentClaims = 0;

    @Column(name = "starts_at", nullable = false)
    public Instant startsAt;

    @Column(name = "expires_at", nullable = false)
    public Instant expiresAt;

    @Column(name = "rotating_token_enabled", nullable = false)
    public Boolean rotatingTokenEnabled = false;

    @JsonIgnore
    @Column(name = "rotating_secret", nullable = false, length = 128)
    public String rotatingSecret;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt;

    public String computeStatus(Instant now) {
        if (!Boolean.TRUE.equals(isActive))
            return "PAUSED";
        if (now.isBefore(startsAt))
            return "SCHEDULED";
        if (now.isAfter(expiresAt))
            return "EXPIRED";
        if (maxClaims != null && currentClaims >= maxClaims)
            return "EXHAUSTED";
        return "ACTIVE";
    }
}
