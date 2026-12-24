package com.gdgguadalajara.membership.model.dto;

import java.util.UUID;

import com.gdgguadalajara.membership.model.MemberRole;

import jakarta.validation.constraints.NotNull;

public record CreateIssuerMemberRequest(
        UUID accountUuid,
        String email,
        @NotNull(message = "El rol es obligatorio") MemberRole role) {
}
