package com.gdgguadalajara.issuer.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CreateIssuerRequest(
        @NotBlank(message = "El nombre de la organización es obligatorio") String name,
        @NotBlank(message = "La descripción es obligatoria") String description,
        @NotBlank(message = "El sitio web es obligatorio") String url,
        @NotBlank(message = "El correo de contacto es obligatorio") @Email(message = "Correo de contacto inválido") String email,
        String logoUrl,
        String logoBase64) {

}
