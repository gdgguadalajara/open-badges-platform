package com.gdgguadalajara.mail.application;

import java.time.Duration;
import java.time.Instant;

import org.jboss.logging.Logger;

import com.gdgguadalajara.mail.model.EmailDelivery;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class EmailRetentionCleanup {

    private static final Logger LOG = Logger.getLogger(EmailRetentionCleanup.class);

    @Transactional
    @Scheduled(every = "24h")
    public void purgeExpiredRawEmails() {
        var cutoff = Instant.now().minus(Duration.ofDays(30));
        var updated = EmailDelivery.update(
                "recipientEmailRaw = null where recipientEmailRaw is not null and (createdAt < ?1 or assertion.account is not null)",
                cutoff);
        if (updated > 0)
            LOG.infof("Privacidad: Se purgaron %d correos temporales de EmailDelivery.", updated);
    }
}
