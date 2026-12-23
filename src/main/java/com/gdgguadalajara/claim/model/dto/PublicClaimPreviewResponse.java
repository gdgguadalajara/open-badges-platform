package com.gdgguadalajara.claim.model.dto;

import java.time.Instant;
import java.util.UUID;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record PublicClaimPreviewResponse(
        String code,
        String title,
        UUID badgeClassId,
        String badgeName,
        String badgeDescription,
        String badgeImageUrl,
        String criteriaMd,
        UUID issuerId,
        String issuerName,
        String issuerLogoUrl,
        String status,
        boolean rotatingTokenEnabled,
        int currentClaims,
        Integer maxClaims,
        Instant startsAt,
        Instant expiresAt) {
}
