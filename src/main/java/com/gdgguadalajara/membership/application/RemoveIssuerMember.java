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
public class RemoveIssuerMember {

    public void run(UUID issuerUuid, UUID accountUuid) {
        IssuerMember member = IssuerMember.find("issuer.id = ?1 and account.id = ?2", issuerUuid, accountUuid)
                .firstResult();
        if (member == null)
            return;
        if (member.role == MemberRole.OWNER) {
            long ownerCount = IssuerMember.count("issuer.id = ?1 and role = ?2", issuerUuid, MemberRole.OWNER);
            if (ownerCount <= 1)
                throw DomainException.badRequest("No se puede eliminar al último propietario de la organización");
        }
        run(member);
    }

    public void run(IssuerMember member) {
        member.delete();
    }
}
