package com.gdgguadalajara.mail.application;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.gdgguadalajara.audit.application.RecordAuditEvent;
import com.gdgguadalajara.audit.model.AuditAction;
import com.gdgguadalajara.badgeclass.model.BadgeClass;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.mail.model.EmailDelivery;
import com.gdgguadalajara.mail.model.EmailDeliveryStatus;
import com.gdgguadalajara.mail.model.dto.ResendFailedBatchResponse;
import com.gdgguadalajara.mail.model.dto.SendBadgeMailNotificationRequest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class ResendFailedBadgeEmails {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration COOLDOWN = Duration.ofMinutes(15);

    private final SendBadgeMailNotification sendBadgeMailNotification;
    private final RecordAuditEvent recordAuditEvent;

    @Transactional
    public ResendFailedBatchResponse run(UUID issuerUuid, UUID badgeClassUuid) {
        var badge = BadgeClass.<BadgeClass>findById(badgeClassUuid);
        if (badge == null || !badge.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Credencial no encontrada");

        var cutoff = Instant.now().minus(COOLDOWN);
        var failed = EmailDelivery.<EmailDelivery>find(
                "assertion.badgeClass.id = ?1 and assertion.isRevoked = false and status in ?2",
                badgeClassUuid,
                List.of(EmailDeliveryStatus.FAILED, EmailDeliveryStatus.BOUNCED)).list();

        var eligible = failed.stream()
                .filter(d -> d.attemptCount < MAX_ATTEMPTS)
                .filter(d -> d.lastAttemptAt == null || d.lastAttemptAt.isBefore(cutoff))
                .map(d -> {
                    var email = d.assertion.account != null ? d.assertion.account.email : d.recipientEmailRaw;
                    return email != null ? new SendBadgeMailNotificationRequest(d.assertion, email) : null;
                })
                .filter(r -> r != null)
                .toList();

        if (!eligible.isEmpty()) {
            sendBadgeMailNotification.run(eligible);
            recordAuditEvent.run(
                    issuerUuid,
                    AuditAction.RESEND_EMAIL,
                    "BadgeClass",
                    badgeClassUuid,
                    Map.of("resentCount", eligible.size(), "skippedCount", failed.size() - eligible.size()));
        }

        return new ResendFailedBatchResponse(failed.size(), eligible.size(), failed.size() - eligible.size());
    }
}
