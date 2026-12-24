package com.gdgguadalajara.mail.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.apache.commons.codec.digest.DigestUtils;

import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.audit.application.RecordAuditEvent;
import com.gdgguadalajara.audit.model.AuditAction;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.common.utils.EmailValidator;
import com.gdgguadalajara.mail.model.EmailDelivery;
import com.gdgguadalajara.mail.model.dto.ResendEmailResponse;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class ResendAssertionEmail {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration COOLDOWN = Duration.ofMinutes(15);

    private final SendBadgeMailNotification sendBadgeMailNotification;
    private final RecordAuditEvent recordAuditEvent;

    @Transactional
    public ResendEmailResponse run(UUID issuerUuid, UUID badgeClassUuid, UUID assertionUuid, String confirmEmail) {
        var assertion = Assertion.<Assertion>findById(assertionUuid);
        if (assertion == null
                || !assertion.badgeClass.id.equals(badgeClassUuid)
                || !assertion.badgeClass.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Acreditación no encontrada");

        if (Boolean.TRUE.equals(assertion.isRevoked))
            throw DomainException.badRequest("No se puede reenviar el correo de una credencial revocada");

        var delivery = EmailDelivery.<EmailDelivery>find("assertion.id = ?1", assertion.id).firstResult();
        if (delivery != null) {
            if (delivery.attemptCount >= MAX_ATTEMPTS)
                throw DomainException.badRequest("Se alcanzó el límite máximo de " + MAX_ATTEMPTS + " intentos de envío");
            if (delivery.lastAttemptAt != null && delivery.lastAttemptAt.plus(COOLDOWN).isAfter(Instant.now()))
                throw DomainException.badRequest("Debes esperar 15 minutos entre reenvíos para el mismo destinatario");
        }

        String targetEmail = resolveEmail(assertion, delivery, confirmEmail);
        var updated = sendBadgeMailNotification.sendSingle(assertion, targetEmail);

        recordAuditEvent.run(
                issuerUuid,
                AuditAction.RESEND_EMAIL,
                "Assertion",
                assertion.id,
                Map.of("status", updated.status.name(), "attemptCount", updated.attemptCount));

        return new ResendEmailResponse(
                assertion.id,
                updated.status,
                updated.attemptCount,
                updated.lastAttemptAt,
                updated.lastError);
    }

    private String resolveEmail(Assertion assertion, EmailDelivery delivery, String confirmEmail) {
        if (assertion.account != null && assertion.account.email != null)
            return assertion.account.email;
        if (delivery != null && delivery.recipientEmailRaw != null && !delivery.recipientEmailRaw.isBlank())
            return delivery.recipientEmailRaw;
        if (confirmEmail != null && !confirmEmail.isBlank()) {
            var normalized = EmailValidator.normalize(confirmEmail);
            if (!EmailValidator.isValid(normalized))
                throw DomainException.badRequest("El correo proporcionado no es válido");
            var hash = DigestUtils.sha256Hex(normalized);
            if (!hash.equals(assertion.recipientEmail))
                throw DomainException.badRequest("El correo ingresado no coincide con el destinatario original");
            return normalized;
        }
        throw DomainException.badRequest(
                "El correo original ya fue purgado por privacidad; proporciónalo para confirmar antes de reenviar");
    }
}
