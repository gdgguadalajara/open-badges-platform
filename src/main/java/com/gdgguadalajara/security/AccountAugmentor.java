package com.gdgguadalajara.security;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.assertion.application.ClaimAssertions;
import com.gdgguadalajara.common.utils.EmailValidator;

import io.quarkus.oidc.UserInfo;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.SecurityIdentityAugmentor;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class AccountAugmentor implements SecurityIdentityAugmentor {

    private final ClaimAssertions claimAssertions;
    private final Set<String> provisionedSuperAdmins = ConcurrentHashMap.newKeySet();

    @ConfigProperty(name = "com.gdgguadalajara.open-badges-platform.security.super-admins")
    Optional<List<String>> superAdmins;

    @Override
    public Uni<SecurityIdentity> augment(SecurityIdentity identity, AuthenticationRequestContext context) {
        if (identity.isAnonymous())
            return Uni.createFrom().item(identity);

        UserInfo userInfo = identity.getAttribute("userinfo");
        String email = null;
        String name = null;

        if (userInfo != null) {
            email = userInfo.getString("email");
            name = userInfo.getString("name");
        }
        if (email == null)
            email = identity.getPrincipal().getName();
        if (email == null || email.isBlank())
            return Uni.createFrom().item(identity);

        final String normalizedEmail = EmailValidator.normalize(email);
        if (!isSuperAdmin(normalizedEmail) || provisionedSuperAdmins.contains(normalizedEmail))
            return Uni.createFrom().item(identity);

        final String finalName = name != null ? name : "";
        return context.runBlocking(() -> ensureSuperAdmin(identity, normalizedEmail, finalName));
    }

    @ActivateRequestContext
    public SecurityIdentity ensureSuperAdmin(SecurityIdentity identity, String email, String name) {
        var account = Account.<Account>find("email", email).firstResult();
        if (account == null) {
            account = createSuperAdmin(email, name);
            claimAssertions.run(account);
        }
        provisionedSuperAdmins.add(email);
        return identity;
    }

    private boolean isSuperAdmin(String normalizedEmail) {
        return superAdmins
                .map(list -> list.stream().map(EmailValidator::normalize).anyMatch(normalizedEmail::equals))
                .orElse(false);
    }

    @Transactional
    Account createSuperAdmin(String email, String name) {
        var account = new Account();
        account.email = email;
        account.fullName = name;
        account.isSuperAdmin = true;
        account.persistAndFlush();
        return account;
    }
}
