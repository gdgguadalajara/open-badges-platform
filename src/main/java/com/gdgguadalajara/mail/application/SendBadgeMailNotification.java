package com.gdgguadalajara.mail.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.mail.ResendClient;
import com.gdgguadalajara.mail.model.EmailDelivery;
import com.gdgguadalajara.mail.model.EmailDeliveryStatus;
import com.gdgguadalajara.mail.model.dto.ResendRequest;
import com.gdgguadalajara.mail.model.dto.SendBadgeMailNotificationRequest;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class SendBadgeMailNotification {

    private static final Logger LOG = Logger.getLogger(SendBadgeMailNotification.class);
    private static final int RESEND_BATCH_MAX_SIZE = 100;

    @Inject
    @RestClient
    ResendClient resendClient;

    @ConfigProperty(name = "resend.from")
    String FROM;

    @ConfigProperty(name = "resend.api.key")
    String apiKey;

    @ConfigProperty(name = "resend.batch.enabled", defaultValue = "true")
    boolean batchEnabled;

    @ConfigProperty(name = "com.gdgguadalajara.open-badges-platform.domain")
    public String domain;

    @CheckedTemplate
    public static class Templates {
        public static native TemplateInstance email(String baseUrl, Assertion assertion);
    }

    @Transactional
    public void run(List<SendBadgeMailNotificationRequest> requests) {
        if (requests == null || requests.isEmpty())
            return;

        List<EmailDelivery> deliveries = new ArrayList<>(requests.size());
        List<ResendRequest> payloadRequests = new ArrayList<>(requests.size());

        for (var r : requests) {
            var delivery = getOrCreateDelivery(r.assertion(), r.email());
            deliveries.add(delivery);
            payloadRequests.add(buildResendRequest(r.assertion(), r.email()));
        }

        var authorization = "Bearer " + apiKey;

        if (batchEnabled) {
            for (int i = 0; i < payloadRequests.size(); i += RESEND_BATCH_MAX_SIZE) {
                int end = Math.min(i + RESEND_BATCH_MAX_SIZE, payloadRequests.size());
                var chunkRequests = payloadRequests.subList(i, end);
                var chunkDeliveries = deliveries.subList(i, end);
                var attemptTime = Instant.now();
                try {
                    var response = resendClient.sendBatch(authorization, chunkRequests);
                    var items = response != null && response.data() != null ? response.data() : List.<com.gdgguadalajara.mail.model.dto.ResendResponse>of();
                    for (int j = 0; j < chunkDeliveries.size(); j++) {
                        var delivery = chunkDeliveries.get(j);
                        delivery.attemptCount += 1;
                        delivery.lastAttemptAt = attemptTime;
                        delivery.status = EmailDeliveryStatus.SENT;
                        delivery.lastError = null;
                        if (j < items.size() && items.get(j) != null)
                            delivery.providerMessageId = items.get(j).id();
                        delivery.persist();
                    }
                } catch (Exception e) {
                    LOG.errorf(e, "Error enviando lote de %d correos de insignia", chunkRequests.size());
                    for (var delivery : chunkDeliveries) {
                        delivery.attemptCount += 1;
                        delivery.lastAttemptAt = attemptTime;
                        delivery.status = EmailDeliveryStatus.FAILED;
                        delivery.lastError = truncateError(e.getMessage());
                        delivery.persist();
                    }
                }
            }
            return;
        }

        for (int i = 0; i < payloadRequests.size(); i++) {
            var emailRequest = payloadRequests.get(i);
            var delivery = deliveries.get(i);
            var attemptTime = Instant.now();
            delivery.attemptCount += 1;
            delivery.lastAttemptAt = attemptTime;
            try {
                var response = resendClient.sendEmail(authorization, emailRequest);
                delivery.status = EmailDeliveryStatus.SENT;
                delivery.lastError = null;
                if (response != null)
                    delivery.providerMessageId = response.id();
            } catch (Exception e) {
                LOG.errorf(e, "Error enviando correo de insignia a %s", emailRequest.to());
                delivery.status = EmailDeliveryStatus.FAILED;
                delivery.lastError = truncateError(e.getMessage());
            }
            delivery.persist();
        }
    }

    @Transactional
    public EmailDelivery sendSingle(Assertion assertion, String email) {
        var delivery = getOrCreateDelivery(assertion, email);
        var emailRequest = buildResendRequest(assertion, email);
        delivery.attemptCount += 1;
        delivery.lastAttemptAt = Instant.now();
        try {
            var response = resendClient.sendEmail("Bearer " + apiKey, emailRequest);
            delivery.status = EmailDeliveryStatus.SENT;
            delivery.lastError = null;
            if (response != null)
                delivery.providerMessageId = response.id();
        } catch (Exception e) {
            LOG.errorf(e, "Error reenviando correo de insignia para acreditación %s", assertion.id);
            delivery.status = EmailDeliveryStatus.FAILED;
            delivery.lastError = truncateError(e.getMessage());
        }
        delivery.persistAndFlush();
        return delivery;
    }

    private EmailDelivery getOrCreateDelivery(Assertion assertion, String email) {
        var existing = EmailDelivery.<EmailDelivery>find("assertion.id = ?1", assertion.id).firstResult();
        if (existing != null) {
            if (existing.recipientEmailRaw == null && assertion.account == null && email != null)
                existing.recipientEmailRaw = email;
            if (existing.recipientHint == null && email != null)
                existing.recipientHint = EmailDelivery.maskEmail(email);
            return existing;
        }
        var delivery = new EmailDelivery();
        delivery.assertion = assertion;
        delivery.recipientEmailHash = assertion.recipientEmail;
        delivery.recipientHint = EmailDelivery.maskEmail(email);
        delivery.recipientEmailRaw = assertion.account == null ? email : null;
        delivery.status = EmailDeliveryStatus.QUEUED;
        delivery.persist();
        return delivery;
    }

    private ResendRequest buildResendRequest(Assertion assertion, String email) {
        return new ResendRequest(
                FROM,
                email,
                "Has obtenido una insignia de " + assertion.badgeClass.issuer.name,
                Templates.email(domain, assertion).render());
    }

    private String truncateError(String msg) {
        if (msg == null)
            return "Error desconocido al enviar correo";
        return msg.length() > 500 ? msg.substring(0, 500) : msg;
    }
}
