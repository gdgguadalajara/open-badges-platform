package com.gdgguadalajara.claim.model.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateClaimCampaignStatusRequest(
        @NotNull(message = "El estado es obligatorio") Boolean isActive) {
}
