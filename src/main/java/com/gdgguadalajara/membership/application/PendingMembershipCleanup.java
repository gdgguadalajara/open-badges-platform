package com.gdgguadalajara.membership.application;

import java.time.Instant;

import org.jboss.logging.Logger;

import com.gdgguadalajara.membership.model.PendingMembership;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class PendingMembershipCleanup {

    private static final Logger LOG = Logger.getLogger(PendingMembershipCleanup.class);

    @Transactional
    @Scheduled(every = "24h")
    public void deleteExpiredInvitations() {
        var deleted = PendingMembership.delete("expiresAt < ?1", Instant.now());
        if (deleted > 0)
            LOG.infof("Sincronización: Se eliminaron %d invitaciones de organización expiradas.", deleted);
    }
}
