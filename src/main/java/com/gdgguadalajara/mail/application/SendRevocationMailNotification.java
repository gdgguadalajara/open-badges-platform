package com.gdgguadalajara.mail.application;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.mail.ResendClient;
import com.gdgguadalajara.mail.model.dto.ResendRequest;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class SendRevocationMailNotification {

    private static final Logger LOG = Logger.getLogger(SendRevocationMailNotification.class);

    @Inject
    @RestClient
    ResendClient resendClient;

    @ConfigProperty(name = "resend.from")
    String FROM;

    @ConfigProperty(name = "resend.api.key")
    String apiKey;

    @ConfigProperty(name = "com.gdgguadalajara.open-badges-platform.domain")
    public String domain;

    @CheckedTemplate
    public static class Templates {
        public static native TemplateInstance email(String baseUrl, Assertion assertion);
    }

    public void run(Assertion assertion, String recipientEmail) {
        if (recipientEmail == null || recipientEmail.isBlank())
            return;
        var request = new ResendRequest(
                FROM,
                recipientEmail,
                "Aviso de revocación: " + assertion.badgeClass.name,
                Templates.email(domain, assertion).render());
        try {
            resendClient.sendEmail("Bearer " + apiKey, request);
        } catch (Exception e) {
            LOG.errorf(e, "Error enviando notificación de revocación para acreditación %s", assertion.id);
        }
    }
}
