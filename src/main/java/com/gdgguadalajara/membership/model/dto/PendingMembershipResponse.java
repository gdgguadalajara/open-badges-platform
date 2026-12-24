package com.gdgguadalajara.membership.model.dto;

import java.time.Instant;
import java.util.UUID;

import com.gdgguadalajara.membership.model.MemberRole;
import com.gdgguadalajara.membership.model.PendingMembership;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record PendingMembershipResponse(
        UUID id,
        UUID issuerId,
        String email,
        MemberRole role,
        Instant expiresAt,
        Instant createdAt) {

    public static PendingMembershipResponse fromEntity(PendingMembership p) {
        return new PendingMembershipResponse(
                p.id,
                p.issuer.id,
                p.email,
                p.role,
                p.expiresAt,
                p.createdAt);
    }
}
