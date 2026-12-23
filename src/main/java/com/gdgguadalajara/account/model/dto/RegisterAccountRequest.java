package com.gdgguadalajara.account.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RegisterAccountRequest(
        @NotBlank(message = "El nombre es obligatorio") String name,
        @NotNull(message = "Debe aceptar los términos y condiciones") Boolean acceptedLegal) {
}
