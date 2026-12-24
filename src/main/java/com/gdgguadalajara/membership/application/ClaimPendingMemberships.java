package com.gdgguadalajara.membership.application;

import java.time.Instant;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.common.utils.EmailValidator;
import com.gdgguadalajara.membership.model.IssuerMember;
import com.gdgguadalajara.membership.model.PendingMembership;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ClaimPendingMemberships {

    @Transactional
    public void run(Account account) {
        if (account == null || account.email == null || account.email.isBlank())
            return;

        var email = EmailValidator.normalize(account.email);
        var invites = PendingMembership.<PendingMembership>find(
                "email = ?1 and expiresAt > ?2", email, Instant.now()).list();
        if (invites.isEmpty())
            return;

        for (var invite : invites) {
            boolean alreadyMember = IssuerMember.count(
                    "issuer.id = ?1 and account.id = ?2", invite.issuer.id, account.id) > 0;
            if (!alreadyMember) {
                var member = new IssuerMember();
                member.issuer = invite.issuer;
                member.account = account;
                member.role = invite.role;
                member.persist();
            }
            invite.delete();
        }
    }
}
