package com.gdgguadalajara.account.application;

import java.time.Instant;

import org.jboss.logging.Logger;

import com.gdgguadalajara.account.model.LinkedEmail;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class EmailCleanup {

    private static final Logger LOG = Logger.getLogger(EmailCleanup.class);

    @Transactional
    @Scheduled(every = "1h")
    public void deleteExpiredCodes() {
        var deleted = LinkedEmail.delete("verified = false AND expiresAt < ?1", Instant.now());
        if (deleted > 0)
            LOG.infof("Sincronización: Se eliminaron %d códigos de verificación expirados.", deleted);
    }
}
