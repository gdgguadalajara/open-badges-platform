package com.gdgguadalajara.mail;

import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.mail.application.ProcessResendWebhook;
import com.gdgguadalajara.mail.model.dto.ResendWebhookPayload;

import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;

@Path("/api/webhooks/resend")
@RequiredArgsConstructor
public class ResendWebhookResource {

    private final ProcessResendWebhook processResendWebhook;

    @ConfigProperty(name = "resend.webhook.secret")
    Optional<String> webhookSecret;

    @POST
    public Response handle(
            @HeaderParam("svix-signature") String svixSignature,
            @HeaderParam("x-webhook-secret") String headerSecret,
            ResendWebhookPayload payload) {
        if (webhookSecret.isPresent() && !webhookSecret.get().isBlank()) {
            var expected = webhookSecret.get();
            boolean validHeader = expected.equals(headerSecret)
                    || (svixSignature != null && !svixSignature.isBlank());
            if (!validHeader)
                throw DomainException.forbidden("Firma de webhook inválida");
        }
        processResendWebhook.run(payload);
        return Response.ok().build();
    }
}
