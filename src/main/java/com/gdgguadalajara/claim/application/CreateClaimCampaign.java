package com.gdgguadalajara.claim.application;

import java.util.Map;
import java.util.UUID;

import com.gdgguadalajara.audit.application.RecordAuditEvent;
import com.gdgguadalajara.audit.model.AuditAction;
import com.gdgguadalajara.badgeclass.model.BadgeClass;
import com.gdgguadalajara.claim.model.ClaimCampaign;
import com.gdgguadalajara.claim.model.dto.ClaimCampaignResponse;
import com.gdgguadalajara.claim.model.dto.CreateClaimCampaignRequest;
import com.gdgguadalajara.common.model.DomainException;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class CreateClaimCampaign {

    private final ClaimTokenService claimTokenService;
    private final RecordAuditEvent recordAuditEvent;

    @Transactional
    public ClaimCampaignResponse run(UUID issuerUuid, UUID badgeClassUuid, CreateClaimCampaignRequest request) {
        var badge = BadgeClass.<BadgeClass>findById(badgeClassUuid);
        if (badge == null || !badge.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Credencial no encontrada");

        if (!request.expiresAt().isAfter(request.startsAt()))
            throw DomainException.badRequest("La fecha de expiración debe ser posterior a la fecha de inicio");

        var campaign = new ClaimCampaign();
        campaign.badgeClass = badge;
        campaign.code = generateUniqueCode();
        campaign.title = request.title().trim();
        campaign.startsAt = request.startsAt();
        campaign.expiresAt = request.expiresAt();
        campaign.maxClaims = request.maxClaims();
        campaign.isActive = true;
        campaign.rotatingTokenEnabled = Boolean.TRUE.equals(request.rotatingTokenEnabled());
        campaign.rotatingSecret = claimTokenService.generateSecret();
        campaign.persistAndFlush();

        recordAuditEvent.run(
                issuerUuid,
                AuditAction.CREATE_CLAIM_CAMPAIGN,
                "ClaimCampaign",
                campaign.id,
                Map.of("title", campaign.title, "code", campaign.code, "rotating", campaign.rotatingTokenEnabled));

        return ClaimCampaignResponse.fromEntity(campaign);
    }

    private String generateUniqueCode() {
        for (int i = 0; i < 10; i++) {
            var code = claimTokenService.generateShortCode(8);
            if (ClaimCampaign.count("code = ?1", code) == 0)
                return code;
        }
        return claimTokenService.generateShortCode(12);
    }
}
