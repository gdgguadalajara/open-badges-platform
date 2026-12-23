package com.gdgguadalajara.account.model.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateAccountRequest(
        @NotBlank(message = "El nombre es obligatorio") String name) {
}
