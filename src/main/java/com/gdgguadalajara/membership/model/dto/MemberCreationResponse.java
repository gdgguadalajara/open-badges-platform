package com.gdgguadalajara.membership.model.dto;

import com.gdgguadalajara.membership.model.IssuerMember;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record MemberCreationResponse(
        boolean pending,
        IssuerMember member,
        PendingMembershipResponse invitation) {
}
