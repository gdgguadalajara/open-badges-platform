package com.gdgguadalajara.claim.model.dto;

import java.time.Instant;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateClaimCampaignRequest(
        @NotBlank(message = "El título de la campaña es obligatorio") String title,
        @NotNull(message = "La fecha de inicio es obligatoria") Instant startsAt,
        @NotNull(message = "La fecha de expiración es obligatoria") Instant expiresAt,
        @Min(value = 1, message = "El cupo máximo debe ser al menos 1") Integer maxClaims,
        Boolean rotatingTokenEnabled) {
}
