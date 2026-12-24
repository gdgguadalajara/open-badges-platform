package com.gdgguadalajara.claim.model.dto;

import java.util.UUID;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record RedeemClaimResponse(
        UUID assertionId,
        boolean alreadyClaimed,
        String badgeName,
        String issuerName) {
}
