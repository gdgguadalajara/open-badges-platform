package com.gdgguadalajara.account.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LinkEmailRequest(
        @NotBlank(message = "El correo electrónico es obligatorio") @Email(message = "Correo electrónico inválido") String email) {
}
