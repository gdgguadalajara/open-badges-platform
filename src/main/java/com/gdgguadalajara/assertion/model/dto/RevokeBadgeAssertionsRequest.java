package com.gdgguadalajara.assertion.model.dto;

import java.util.List;
import java.util.UUID;

import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RegisterForReflection
public record RevokeBadgeAssertionsRequest(
        @NotBlank(message = "El motivo de revocación es obligatorio")
        @Size(min = 5, max = 255, message = "El motivo debe tener entre 5 y 255 caracteres")
        String reason,
        List<UUID> assertionIds) {
}
