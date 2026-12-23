package com.gdgguadalajara.membership.application;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.common.utils.EmailValidator;
import com.gdgguadalajara.issuer.model.Issuer;
import com.gdgguadalajara.mail.application.SendMemberInviteMailNotification;
import com.gdgguadalajara.membership.model.IssuerMember;
import com.gdgguadalajara.membership.model.MemberRole;
import com.gdgguadalajara.membership.model.PendingMembership;
import com.gdgguadalajara.membership.model.dto.CreateIssuerMemberRequest;
import com.gdgguadalajara.membership.model.dto.MemberCreationResponse;
import com.gdgguadalajara.membership.model.dto.PendingMembershipResponse;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
@Transactional
public class CreateIssuerMember {

    private static final Duration INVITATION_TTL = Duration.ofDays(14);

    private final SendMemberInviteMailNotification sendMemberInviteMailNotification;

    public MemberCreationResponse run(UUID issuerUuid, CreateIssuerMemberRequest request) {
        if (request.accountUuid() == null && (request.email() == null || request.email().isBlank()))
            throw DomainException.badRequest("Debe especificar una cuenta o un correo electrónico");

        var issuer = Issuer.<Issuer>findById(issuerUuid);
        if (issuer == null)
            throw DomainException.notFound("Emisor no encontrado");

        Account account = null;
        String normalizedEmail = null;

        if (request.accountUuid() != null)
            account = Account.<Account>findById(request.accountUuid());

        if (account == null && request.email() != null && !request.email().isBlank()) {
            normalizedEmail = EmailValidator.normalize(request.email());
            if (!EmailValidator.isValid(normalizedEmail))
                throw DomainException.badRequest("El correo electrónico no es válido");
            account = Account.<Account>find("email", normalizedEmail).firstResult();
        }

        if (account != null) {
            var existing = IssuerMember.<IssuerMember>find("issuer = ?1 and account = ?2", issuer, account)
                    .firstResult();
            if (existing != null)
                throw DomainException.badRequest("El miembro ya existe en esta organización");

            var created = run(issuer, account, request.role());
            PendingMembership.delete("issuer = ?1 and email = ?2", issuer, account.email);
            return new MemberCreationResponse(false, created, null);
        }

        if (normalizedEmail == null)
            throw DomainException.notFound("Cuenta no encontrada");

        var existingInvite = PendingMembership.<PendingMembership>find(
                "issuer = ?1 and email = ?2", issuer, normalizedEmail).firstResult();
        if (existingInvite == null) {
            existingInvite = new PendingMembership();
            existingInvite.issuer = issuer;
            existingInvite.email = normalizedEmail;
        }
        existingInvite.role = request.role();
        existingInvite.expiresAt = Instant.now().plus(INVITATION_TTL);
        existingInvite.persistAndFlush();

        sendMemberInviteMailNotification.run(normalizedEmail, issuer.name, request.role());

        return new MemberCreationResponse(true, null, PendingMembershipResponse.fromEntity(existingInvite));
    }

    public IssuerMember run(Issuer issuer, Account account, MemberRole role) {
        var issuerMember = new IssuerMember();
        issuerMember.issuer = issuer;
        issuerMember.account = account;
        issuerMember.role = role;
        issuerMember.persistAndFlush();
        return issuerMember;
    }
}
