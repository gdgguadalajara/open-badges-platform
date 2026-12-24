package com.gdgguadalajara.mail.application;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import com.gdgguadalajara.mail.ResendClient;
import com.gdgguadalajara.mail.model.dto.ResendRequest;
import com.gdgguadalajara.membership.model.MemberRole;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class SendMemberInviteMailNotification {

    private static final Logger LOG = Logger.getLogger(SendMemberInviteMailNotification.class);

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
        public static native TemplateInstance email(String baseUrl, String issuerName, String roleLabel);
    }

    public void run(String email, String issuerName, MemberRole role) {
        var roleLabel = role == MemberRole.OWNER ? "Propietario" : "Administrador";
        var request = new ResendRequest(
                FROM,
                email,
                "Invitación para administrar " + issuerName,
                Templates.email(domain, issuerName, roleLabel).render());
        try {
            resendClient.sendEmail("Bearer " + apiKey, request);
        } catch (Exception e) {
            LOG.errorf(e, "Error enviando invitación de organización a %s", email);
        }
    }
}
