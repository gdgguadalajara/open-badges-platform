package com.gdgguadalajara.assertion.application;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.assertion.model.dto.RevokeAssertionRequest;
import com.gdgguadalajara.assertion.model.dto.RevokeAssertionResponse;
import com.gdgguadalajara.audit.application.RecordAuditEvent;
import com.gdgguadalajara.audit.model.AuditAction;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.mail.application.SendRevocationMailNotification;
import com.gdgguadalajara.mail.model.EmailDelivery;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class RevokeAssertion {

    private final AssertionMetadata assertionMetadata;
    private final RecordAuditEvent recordAuditEvent;
    private final SendRevocationMailNotification sendRevocationMailNotification;

    @Transactional
    public RevokeAssertionResponse run(UUID issuerUuid, UUID assertionUuid, RevokeAssertionRequest request) {
        if (request.reason() == null || request.reason().trim().length() < 5)
            throw DomainException.badRequest("El motivo de revocación debe tener al menos 5 caracteres");

        Assertion assertion = Assertion.<Assertion>findById(assertionUuid);
        if (assertion == null || !assertion.badgeClass.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Acreditación no encontrada");

        if (assertion.isRevoked)
            throw DomainException.badRequest("La credencial ya se encuentra revocada");

        var reason = request.reason().trim();
        assertion.isRevoked = true;
        assertion.isPublic = false;
        assertion.revocationReason = reason;
        assertionMetadata.regenerate(assertion);
        assertion.persist();

        recordAuditEvent.run(
                issuerUuid,
                AuditAction.REVOKE_ASSERTION,
                "Assertion",
                assertion.id,
                Map.of("reason", reason, "notifyRecipient", Boolean.TRUE.equals(request.notifyRecipient())));

        if (Boolean.TRUE.equals(request.notifyRecipient())) {
            String recipientEmail = resolveRecipientEmail(assertion);
            if (recipientEmail != null)
                sendRevocationMailNotification.run(assertion, recipientEmail);
        }

        return new RevokeAssertionResponse(assertion.id, true, reason, Instant.now());
    }

    private String resolveRecipientEmail(Assertion assertion) {
        if (assertion.account != null && assertion.account.email != null)
            return assertion.account.email;
        var delivery = EmailDelivery.<EmailDelivery>find("assertion.id = ?1", assertion.id).firstResult();
        return delivery != null ? delivery.recipientEmailRaw : null;
    }
}
