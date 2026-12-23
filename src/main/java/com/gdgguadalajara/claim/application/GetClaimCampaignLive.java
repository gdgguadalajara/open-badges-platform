package com.gdgguadalajara.claim.application;

import java.time.Instant;
import java.util.UUID;

import com.gdgguadalajara.claim.model.ClaimCampaign;
import com.gdgguadalajara.claim.model.dto.ClaimCampaignLiveResponse;
import com.gdgguadalajara.common.model.DomainException;

import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class GetClaimCampaignLive {

    private final ClaimTokenService claimTokenService;

    public ClaimCampaignLiveResponse run(UUID issuerUuid, UUID campaignId) {
        var campaign = ClaimCampaign.<ClaimCampaign>findById(campaignId);
        if (campaign == null || !campaign.badgeClass.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Campaña no encontrada");

        var now = Instant.now();
        boolean rotating = Boolean.TRUE.equals(campaign.rotatingTokenEnabled);
        String token = rotating ? claimTokenService.currentRotatingToken(campaign.rotatingSecret, now) : null;
        int remaining = rotating ? claimTokenService.secondsRemainingInWindow(now) : 0;
        String badgeImageUrl = campaign.badgeClass.image != null
                ? "/api/storage/images/" + campaign.badgeClass.image.id
                : null;

        return new ClaimCampaignLiveResponse(
                campaign.id,
                campaign.badgeClass.issuer.id,
                campaign.badgeClass.id,
                campaign.code,
                campaign.title,
                campaign.badgeClass.name,
                badgeImageUrl,
                campaign.badgeClass.issuer.name,
                Boolean.TRUE.equals(campaign.isActive),
                campaign.computeStatus(now),
                campaign.currentClaims,
                campaign.maxClaims,
                campaign.startsAt,
                campaign.expiresAt,
                rotating,
                token,
                remaining);
    }
}
