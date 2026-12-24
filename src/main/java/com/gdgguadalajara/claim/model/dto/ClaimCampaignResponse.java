package com.gdgguadalajara.claim.model.dto;

import java.time.Instant;
import java.util.UUID;

import com.gdgguadalajara.claim.model.ClaimCampaign;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record ClaimCampaignResponse(
        UUID id,
        UUID badgeClassId,
        String code,
        String title,
        boolean isActive,
        String status,
        Integer maxClaims,
        int currentClaims,
        Instant startsAt,
        Instant expiresAt,
        boolean rotatingTokenEnabled,
        Instant createdAt) {

    public static ClaimCampaignResponse fromEntity(ClaimCampaign c) {
        return new ClaimCampaignResponse(
                c.id,
                c.badgeClass.id,
                c.code,
                c.title,
                Boolean.TRUE.equals(c.isActive),
                c.computeStatus(Instant.now()),
                c.maxClaims,
                c.currentClaims,
                c.startsAt,
                c.expiresAt,
                Boolean.TRUE.equals(c.rotatingTokenEnabled),
                c.createdAt);
    }
}
