package com.gdgguadalajara.account.application;

import java.net.URI;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.account.model.dto.UpdateAccountRequest;
import com.gdgguadalajara.assertion.application.CreateAssertion;
import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.authentication.application.GetCurrentSession;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.storage.application.CreateImage;
import com.gdgguadalajara.storage.model.Image;
import com.gdgguadalajara.storage.model.ImageUsage;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class UpdateAccount {

    private static final Set<String> GITHUB_HOSTS = Set.of("github.com", "www.github.com");
    private static final Set<String> GITLAB_HOSTS = Set.of("gitlab.com", "www.gitlab.com");
    private static final Set<String> LINKEDIN_HOSTS = Set.of("linkedin.com", "www.linkedin.com");
    private static final Set<String> STACKOVERFLOW_HOSTS = Set.of("stackoverflow.com", "www.stackoverflow.com");
    private static final Set<String> X_HOSTS = Set.of("x.com", "www.x.com", "twitter.com", "www.twitter.com");

    private final GetCurrentSession getCurrentSession;
    private final CreateImage createImage;

    @ConfigProperty(name = "com.gdgguadalajara.open-badges-platform.domain")
    public String domain;

    @Transactional
    public Account run(UpdateAccountRequest request) {
        var account = getCurrentSession.run();
        var newName = request.name().trim();
        var nameChanged = !Objects.equals(account.fullName, newName);

        account.fullName = newName;
        account.company = trimToNull(request.company());
        account.jobTitle = trimToNull(request.jobTitle());
        account.websiteUrl = normalizeUrl(request.websiteUrl(), null, "Sitio web");
        account.githubUrl = normalizeUrl(request.githubUrl(), GITHUB_HOSTS, "GitHub");
        account.gitlabUrl = normalizeUrl(request.gitlabUrl(), GITLAB_HOSTS, "GitLab");
        account.linkedinUrl = normalizeUrl(request.linkedinUrl(), LINKEDIN_HOSTS, "LinkedIn");
        account.stackoverflowUrl = normalizeUrl(request.stackoverflowUrl(), STACKOVERFLOW_HOSTS, "Stack Overflow");
        account.xUrl = normalizeUrl(request.xUrl(), X_HOSTS, "X");

        UUID oldAvatarId = account.avatarImageId;
        if (request.avatarBase64() != null && !request.avatarBase64().isBlank()) {
            var newImage = createImage.fromBase64(request.avatarBase64(), ImageUsage.AVATAR);
            account.avatarImageId = newImage.id;
        } else if (Boolean.TRUE.equals(request.removeAvatar())) {
            account.avatarImageId = null;
        }

        account.persistAndFlush();

        if (oldAvatarId != null && !Objects.equals(oldAvatarId, account.avatarImageId)) {
            Image.deleteById(oldAvatarId);
        }

        if (nameChanged) {
            var assertions = Assertion.<Assertion>list("account = ?1", account);
            for (var assertion : assertions) {
                assertion.htmlPayload = CreateAssertion.Templates.htmlPayload(domain, assertion).render()
                        .replaceAll("(?s)", "")
                        .replaceAll("(?s)\\s+", " ")
                        .replaceAll("> <", "><")
                        .replaceAll("\\s+\\{", "{")
                        .replaceAll("\\{\\s+", "{")
                        .replaceAll(";\\s+", ";")
                        .trim();
                assertion.persist();
            }
            Assertion.flush();
        }
        return account;
    }

    private String trimToNull(String value) {
        if (value == null)
            return null;
        var trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeUrl(String raw, Set<String> allowedHosts, String label) {
        var value = trimToNull(raw);
        if (value == null)
            return null;

        var candidate = value.matches("(?i)^https?://.*") ? value : "https://" + value;
        URI uri;
        try {
            uri = URI.create(candidate);
        } catch (IllegalArgumentException e) {
            throw DomainException.badRequest("El enlace de " + label + " no es una URL válida");
        }

        var scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if (!scheme.equals("https") && !scheme.equals("http"))
            throw DomainException.badRequest("El enlace de " + label + " debe usar https://");

        var host = uri.getHost() != null ? uri.getHost().toLowerCase(Locale.ROOT) : "";
        if (host.isBlank() || !host.contains("."))
            throw DomainException.badRequest("El enlace de " + label + " no tiene un dominio válido");

        if (allowedHosts != null && !allowedHosts.contains(host))
            throw DomainException.badRequest("El enlace de " + label + " debe pertenecer al dominio de " + label);

        if (candidate.length() > 255)
            throw DomainException.badRequest("El enlace de " + label + " es demasiado largo (máximo 255 caracteres)");

        return candidate;
    }
}
