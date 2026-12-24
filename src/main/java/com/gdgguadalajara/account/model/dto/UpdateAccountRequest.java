package com.gdgguadalajara.account.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateAccountRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 255, message = "El nombre es demasiado largo")
        String name,
        @Size(max = 120, message = "La empresa no puede exceder 120 caracteres")
        String company,
        @Size(max = 120, message = "El puesto no puede exceder 120 caracteres")
        String jobTitle,
        @Size(max = 255, message = "El enlace del sitio web es demasiado largo")
        String websiteUrl,
        @Size(max = 255, message = "El enlace de GitHub es demasiado largo")
        String githubUrl,
        @Size(max = 255, message = "El enlace de GitLab es demasiado largo")
        String gitlabUrl,
        @Size(max = 255, message = "El enlace de LinkedIn es demasiado largo")
        String linkedinUrl,
        @Size(max = 255, message = "El enlace de Stack Overflow es demasiado largo")
        String stackoverflowUrl,
        @Size(max = 255, message = "El enlace de X es demasiado largo")
        String xUrl,
        String avatarBase64,
        Boolean removeAvatar) {
}
