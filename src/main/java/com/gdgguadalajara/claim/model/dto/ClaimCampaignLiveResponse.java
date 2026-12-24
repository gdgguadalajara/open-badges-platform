package com.gdgguadalajara.claim.model.dto;

import java.time.Instant;
import java.util.UUID;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record ClaimCampaignLiveResponse(
        UUID campaignId,
        UUID issuerId,
        UUID badgeClassId,
        String code,
        String title,
        String badgeName,
        String badgeImageUrl,
        String issuerName,
        boolean isActive,
        String status,
        int currentClaims,
        Integer maxClaims,
        Instant startsAt,
        Instant expiresAt,
        boolean rotatingTokenEnabled,
        String rotatingToken,
        int tokenExpiresInSeconds) {
}
