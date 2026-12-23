package com.gdgguadalajara.mail.application;

import org.jboss.logging.Logger;

import com.gdgguadalajara.mail.model.EmailDelivery;
import com.gdgguadalajara.mail.model.EmailDeliveryStatus;
import com.gdgguadalajara.mail.model.dto.ResendWebhookPayload;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ProcessResendWebhook {

    private static final Logger LOG = Logger.getLogger(ProcessResendWebhook.class);

    @Transactional
    public void run(ResendWebhookPayload payload) {
        if (payload == null || payload.type() == null || payload.data() == null || payload.data().emailId() == null)
            return;

        var delivery = EmailDelivery.<EmailDelivery>find("providerMessageId = ?1", payload.data().emailId())
                .firstResult();
        if (delivery == null)
            return;

        switch (payload.type()) {
            case "email.delivered" -> {
                delivery.status = EmailDeliveryStatus.DELIVERED;
                delivery.lastError = null;
            }
            case "email.bounced" -> {
                delivery.status = EmailDeliveryStatus.BOUNCED;
                delivery.lastError = payload.data().reason() != null ? payload.data().reason() : "Correo rebotado";
            }
            case "email.complained" -> {
                delivery.status = EmailDeliveryStatus.COMPLAINED;
                delivery.lastError = "Marcado como spam por el destinatario";
            }
            case "email.delivery_delayed" -> {
                LOG.infof("Entrega retrasada para providerMessageId=%s", payload.data().emailId());
                return;
            }
            default -> {
                return;
            }
        }
        delivery.persist();
    }
}
