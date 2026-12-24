package com.gdgguadalajara.membership.application;

import java.util.UUID;

import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.membership.model.IssuerMember;
import com.gdgguadalajara.membership.model.MemberRole;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
@Transactional
public class UpdateIssuerMember {

    public IssuerMember run(UUID issuerUuid, UUID accountUuid, MemberRole role) {
        var member = IssuerMember.<IssuerMember>find("issuer.id = ?1 and account.id = ?2", issuerUuid, accountUuid)
                .firstResult();
        if (member == null)
            throw DomainException.notFound("Miembro no encontrado");
        if (member.role == MemberRole.OWNER && role != MemberRole.OWNER) {
            long ownerCount = IssuerMember.count("issuer.id = ?1 and role = ?2", issuerUuid, MemberRole.OWNER);
            if (ownerCount <= 1)
                throw DomainException.badRequest("No se puede degradar al último propietario de la organización");
        }
        return run(member, role);
    }

    public IssuerMember run(IssuerMember member, MemberRole role) {
        member.role = role;
        member.persistAndFlush();
        return member;
    }
}
