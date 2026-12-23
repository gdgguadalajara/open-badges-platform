package com.gdgguadalajara.claim.application;

import java.time.Instant;

import com.gdgguadalajara.claim.model.ClaimCampaign;
import com.gdgguadalajara.claim.model.dto.PublicClaimPreviewResponse;
import com.gdgguadalajara.common.model.DomainException;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class GetPublicClaimPreview {

    public PublicClaimPreviewResponse run(String code) {
        if (code == null || code.isBlank())
            throw DomainException.notFound("Campaña no encontrada");

        var campaign = ClaimCampaign.<ClaimCampaign>find("code = ?1", code.trim().toLowerCase()).firstResult();
        if (campaign == null)
            throw DomainException.notFound("Campaña no encontrada");

        var badge = campaign.badgeClass;
        var issuer = badge.issuer;
        String badgeImageUrl = badge.image != null ? "/api/storage/images/" + badge.image.id : null;

        return new PublicClaimPreviewResponse(
                campaign.code,
                campaign.title,
                badge.id,
                badge.name,
                badge.description,
                badgeImageUrl,
                badge.criteriaMd,
                issuer.id,
                issuer.name,
                issuer.logoUrl,
                campaign.computeStatus(Instant.now()),
                Boolean.TRUE.equals(campaign.rotatingTokenEnabled),
                campaign.currentClaims,
                campaign.maxClaims,
                campaign.startsAt,
                campaign.expiresAt);
    }
}
