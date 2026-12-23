package com.gdgguadalajara.issuer.application;

import java.util.Map;
import java.util.UUID;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gdgguadalajara.audit.application.RecordAuditEvent;
import com.gdgguadalajara.audit.model.AuditAction;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.issuer.model.Issuer;
import com.gdgguadalajara.issuer.model.dto.IssuerJsonLd;
import com.gdgguadalajara.issuer.model.dto.UpdateIssuerRequest;
import com.gdgguadalajara.storage.application.CreateImage;
import com.gdgguadalajara.storage.model.ImageUsage;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class UpdateIssuer {

    private final CreateImage createImage;
    private final ObjectMapper objectMapper;
    private final RecordAuditEvent recordAuditEvent;

    @ConfigProperty(name = "com.gdgguadalajara.open-badges-platform.domain")
    public String domain;

    @Transactional
    public Issuer run(UUID issuerUuid, UpdateIssuerRequest request) {
        var issuer = Issuer.<Issuer>findById(issuerUuid);
        if (issuer == null)
            throw DomainException.notFound("Emisor no encontrado");

        String resolvedLogoUrl = issuer.logoUrl;
        if (request.logoBase64() != null && !request.logoBase64().isBlank()) {
            var image = createImage.fromBase64(request.logoBase64(), ImageUsage.ORGANIZATION_LOGO);
            resolvedLogoUrl = domain + "/api/storage/images/" + image.id;
        } else if (request.logoUrl() != null && !request.logoUrl().isBlank()) {
            resolvedLogoUrl = request.logoUrl().trim();
        }

        issuer.name = request.name().trim();
        issuer.description = request.description().trim();
        issuer.url = request.url().trim();
        issuer.email = request.email().trim();
        issuer.logoUrl = resolvedLogoUrl;

        var issuerJsonLd = IssuerJsonLd.fromEntity(domain, issuer);
        try {
            issuer.jsonPayload = objectMapper.writeValueAsString(issuerJsonLd);
        } catch (JsonProcessingException e) {
            throw DomainException.badRequest("Error al regenerar el JSON-LD del emisor");
        }
        issuer.persistAndFlush();

        recordAuditEvent.run(
                issuer.id,
                AuditAction.UPDATE_ISSUER,
                "Issuer",
                issuer.id,
                Map.of("name", issuer.name, "url", issuer.url, "email", issuer.email));

        return issuer;
    }
}
