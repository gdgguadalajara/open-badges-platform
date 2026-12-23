package com.gdgguadalajara.account.application;

import java.time.Instant;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.account.model.LinkedEmail;
import com.gdgguadalajara.assertion.application.ClaimAssertions;
import com.gdgguadalajara.authentication.application.GetCurrentSession;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.common.utils.TokenUtils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

@ApplicationScoped
@AllArgsConstructor
public class ConfirmLinkedEmail {

    private final GetCurrentSession getCurrentSession;
    private final ClaimAssertions claimAssertions;

    @Transactional
    public void run(String code) {
        if (code == null || code.isBlank())
            throw DomainException.badRequest("Código de verificación inválido.");

        String[] payload;
        try {
            payload = TokenUtils.decodeToken(code);
        } catch (IllegalArgumentException e) {
            throw DomainException.badRequest("Código de verificación inválido.");
        }

        if (payload.length < 2 || payload[0].isBlank() || payload[1].isBlank())
            throw DomainException.badRequest("Código de verificación inválido.");

        var currentAccount = getCurrentSession.run();
        var targetEmail = payload[0].trim().toLowerCase();

        var linked = LinkedEmail.<LinkedEmail>find("email = ?1 and verificationCode = ?2",
                targetEmail, payload[1]).firstResult();
        if (linked == null || linked.expiresAt.isBefore(Instant.now())
                || !linked.account.id.equals(currentAccount.id))
            throw DomainException.badRequest("Falló la verificación del correo electrónico.");

        if (Account.count("email = ?1", targetEmail) > 0
                || LinkedEmail.count("email = ?1 and verified = true and id <> ?2", targetEmail, linked.id) > 0)
            throw DomainException.badRequest("Este correo ya fue verificado por otra cuenta.");

        linked.verified = true;
        linked.verificationCode = null;
        linked.persistAndFlush();
        claimAssertions.run(linked.account);
    }

}
