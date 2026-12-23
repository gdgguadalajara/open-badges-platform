package com.gdgguadalajara.badgeclass.model.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateBadgeClassRequest(
        @NotBlank(message = "El nombre de la insignia es obligatorio") String name,
        @NotBlank(message = "La descripción es obligatoria") String description,
        @NotBlank(message = "La imagen de la insignia es obligatoria") String imageBase64,
        String criteriaMd) {
}
