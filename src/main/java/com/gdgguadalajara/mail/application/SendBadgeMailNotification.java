package com.gdgguadalajara.mail.application;

import java.util.List;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.mail.ResendClient;
import com.gdgguadalajara.mail.model.dto.ResendRequest;
import com.gdgguadalajara.mail.model.dto.SendBadgeMailNotificationRequest;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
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

    public void run(List<SendBadgeMailNotificationRequest> requests) {
        var sendEmailRequests = requests.stream().map(r -> new ResendRequest(
                FROM,
                r.email(),
                "Has obtenido una insignia de " + r.assertion().badgeClass.issuer.name,
                Templates.email(domain, r.assertion()).render()))
                .toList();

        var authorization = "Bearer " + apiKey;

        if (batchEnabled) {
            for (int i = 0; i < sendEmailRequests.size(); i += RESEND_BATCH_MAX_SIZE) {
                var chunk = sendEmailRequests.subList(i, Math.min(i + RESEND_BATCH_MAX_SIZE, sendEmailRequests.size()));
                try {
                    resendClient.sendBatch(authorization, chunk);
                } catch (Exception e) {
                    LOG.errorf(e, "Error enviando lote de %d correos de insignia", chunk.size());
                }
            }
            return;
        }

        for (var emailRequest : sendEmailRequests) {
            try {
                resendClient.sendEmail(authorization, emailRequest);
            } catch (Exception e) {
                LOG.errorf(e, "Error enviando correo de insignia a %s", emailRequest.to());
            }
        }
    }
}
