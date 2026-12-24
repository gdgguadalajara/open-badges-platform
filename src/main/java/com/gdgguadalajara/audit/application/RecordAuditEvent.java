package com.gdgguadalajara.audit.application;

import java.util.Map;
import java.util.UUID;

import org.jboss.logging.Logger;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gdgguadalajara.audit.model.AuditAction;
import com.gdgguadalajara.audit.model.AuditLog;
import com.gdgguadalajara.authentication.application.GetCurrentSession;
import com.gdgguadalajara.issuer.model.Issuer;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class RecordAuditEvent {

    private static final Logger LOG = Logger.getLogger(RecordAuditEvent.class);

    private final GetCurrentSession getCurrentSession;
    private final ObjectMapper objectMapper;

    @Transactional
    public void run(UUID issuerUuid, AuditAction action, String targetType, UUID targetId, Map<String, Object> metadata) {
        var log = new AuditLog();
        try {
            log.actorAccount = getCurrentSession.run();
        } catch (Exception ignored) {
            log.actorAccount = null;
        }
        if (issuerUuid != null)
            log.issuer = Issuer.findById(issuerUuid);
        log.action = action;
        log.targetType = targetType;
        log.targetId = targetId;
        if (metadata != null && !metadata.isEmpty()) {
            try {
                log.metadataJson = objectMapper.writeValueAsString(metadata);
            } catch (JsonProcessingException e) {
                LOG.warnf(e, "No se pudo serializar metadata de auditoría para %s", action);
            }
        }
        log.persist();
    }
}
