package com.gdgguadalajara.claim.application;

import java.util.Map;
import java.util.UUID;

import com.gdgguadalajara.audit.application.RecordAuditEvent;
import com.gdgguadalajara.audit.model.AuditAction;
import com.gdgguadalajara.claim.model.ClaimCampaign;
import com.gdgguadalajara.claim.model.dto.ClaimCampaignResponse;
import com.gdgguadalajara.claim.model.dto.UpdateClaimCampaignStatusRequest;
import com.gdgguadalajara.common.model.DomainException;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class UpdateClaimCampaignStatus {

    private final RecordAuditEvent recordAuditEvent;

    @Transactional
    public ClaimCampaignResponse run(UUID issuerUuid, UUID campaignId, UpdateClaimCampaignStatusRequest request) {
        var campaign = ClaimCampaign.<ClaimCampaign>findById(campaignId);
        if (campaign == null || !campaign.badgeClass.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Campaña no encontrada");

        campaign.isActive = request.isActive();
        campaign.persistAndFlush();

        recordAuditEvent.run(
                issuerUuid,
                AuditAction.UPDATE_CLAIM_CAMPAIGN,
                "ClaimCampaign",
                campaign.id,
                Map.of("isActive", campaign.isActive));

        return ClaimCampaignResponse.fromEntity(campaign);
    }
}
