package com.gdgguadalajara.assertion.application;

import java.util.Map;
import java.util.UUID;

import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.assertion.model.dto.UnrevokeAssertionResponse;
import com.gdgguadalajara.audit.application.RecordAuditEvent;
import com.gdgguadalajara.audit.model.AuditAction;
import com.gdgguadalajara.common.model.DomainException;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class UnrevokeAssertion {

    private final AssertionMetadata assertionMetadata;
    private final RecordAuditEvent recordAuditEvent;

    @Transactional
    public UnrevokeAssertionResponse run(UUID issuerUuid, UUID assertionUuid) {
        Assertion assertion = Assertion.<Assertion>findById(assertionUuid);
        if (assertion == null || !assertion.badgeClass.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Acreditación no encontrada");

        if (!assertion.isRevoked)
            throw DomainException.badRequest("La credencial no está revocada");

        assertion.isRevoked = false;
        assertion.isPublic = false;
        assertion.revocationReason = null;
        assertionMetadata.regenerate(assertion);
        assertion.persist();

        recordAuditEvent.run(
                issuerUuid,
                AuditAction.UNREVOKE_ASSERTION,
                "Assertion",
                assertion.id,
                Map.of("restored", true));

        return new UnrevokeAssertionResponse(assertion.id, false);
    }
}
