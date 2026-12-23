package com.gdgguadalajara.assertion.model.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;

public record EmitBadgeRequest(
        @NotEmpty(message = "Debe proporcionar al menos un correo electrónico") List<String> emails,
        String evidenceUrl) {
}
