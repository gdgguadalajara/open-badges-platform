package com.gdgguadalajara.claim.application;

import java.time.Instant;

import org.apache.commons.codec.digest.DigestUtils;

import com.gdgguadalajara.assertion.application.AssertionMetadata;
import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.authentication.application.GetCurrentSession;
import com.gdgguadalajara.claim.model.ClaimCampaign;
import com.gdgguadalajara.claim.model.ClaimRedemption;
import com.gdgguadalajara.claim.model.dto.RedeemClaimRequest;
import com.gdgguadalajara.claim.model.dto.RedeemClaimResponse;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.common.utils.EmailValidator;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class RedeemClaimCampaign {

    private final GetCurrentSession getCurrentSession;
    private final ClaimTokenService claimTokenService;
    private final AssertionMetadata assertionMetadata;

    @Transactional
    public RedeemClaimResponse run(String code, RedeemClaimRequest request) {
        if (code == null || code.isBlank())
            throw DomainException.notFound("Campaña no encontrada");

        var account = getCurrentSession.run();
        var campaign = ClaimCampaign.<ClaimCampaign>find("code = ?1", code.trim().toLowerCase()).firstResult();
        if (campaign == null)
            throw DomainException.notFound("Campaña no encontrada");

        var badge = campaign.badgeClass;

        // Idempotency: if the user already owns this badge (via email or previous claim), return it cleanly
        var existingAssertion = Assertion.<Assertion>find("badgeClass = ?1 and account = ?2", badge, account)
                .firstResult();
        if (existingAssertion != null) {
            return new RedeemClaimResponse(existingAssertion.id, true, badge.name, badge.issuer.name);
        }

        var now = Instant.now();
        var status = campaign.computeStatus(now);
        switch (status) {
            case "PAUSED" -> throw DomainException.badRequest("Esta campaña de reclamo está pausada");
            case "SCHEDULED" -> throw DomainException.badRequest("Esta campaña aún no ha iniciado");
            case "EXPIRED" -> throw DomainException.badRequest("Esta campaña de reclamo ya expiró");
            case "EXHAUSTED" -> throw DomainException.badRequest("Se agotó el cupo máximo de esta campaña");
            default -> {
            }
        }

        if (Boolean.TRUE.equals(campaign.rotatingTokenEnabled)) {
            var candidate = request != null ? request.rotatingToken() : null;
            if (!claimTokenService.verifyRotatingToken(campaign.rotatingSecret, candidate, now))
                throw DomainException.badRequest(
                        "El código QR dinámico ha expirado. Escanea nuevamente el código en pantalla.");
        }

        // Atomic capacity increment to prevent race conditions in massive events
        int updated = ClaimCampaign.update(
                "currentClaims = currentClaims + 1 where id = ?1 and isActive = true and (maxClaims is null or currentClaims < maxClaims)",
                campaign.id);
        if (updated == 0)
            throw DomainException.badRequest("Se agotó el cupo máximo de esta campaña");

        var emailHash = DigestUtils.sha256Hex(EmailValidator.normalize(account.email));
        var assertion = Assertion.<Assertion>find("badgeClass = ?1 and recipientEmail = ?2", badge, emailHash)
                .firstResult();

        if (assertion == null) {
            assertion = new Assertion();
            assertion.badgeClass = badge;
            assertion.account = account;
            assertion.recipientEmail = emailHash;
            assertion.isPublic = false;
            assertion.isRevoked = false;
            assertion.evidence = "";
            assertion.persistAndFlush();
        } else {
            assertion.account = account;
        }

        assertionMetadata.regenerate(assertion);
        assertion.persistAndFlush();

        var redemption = new ClaimRedemption();
        redemption.campaign = campaign;
        redemption.account = account;
        redemption.assertion = assertion;
        redemption.persist();

        return new RedeemClaimResponse(assertion.id, false, badge.name, badge.issuer.name);
    }
}
