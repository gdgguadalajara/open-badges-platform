package com.gdgguadalajara.admin;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.jboss.logging.Logger;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.assertion.application.ClaimAssertions;
import com.gdgguadalajara.assertion.model.Assertion;
import com.gdgguadalajara.authentication.application.GetCurrentSession;
import com.gdgguadalajara.badgeclass.model.BadgeClass;
import com.gdgguadalajara.common.PageBuilder;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.common.model.PaginatedResponse;
import com.gdgguadalajara.common.model.dto.PaginationRequestParams;
import com.gdgguadalajara.issuer.model.Issuer;
import com.gdgguadalajara.membership.model.IssuerMember;
import com.gdgguadalajara.storage.application.BakeImage;

import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import lombok.AllArgsConstructor;

@Path("/api/admin")
@AllArgsConstructor
public class AdminResource {

    private static final Logger LOG = Logger.getLogger(AdminResource.class);

    private final GetCurrentSession getCurrentSession;
    private final BakeImage bakeImage;
    private final ClaimAssertions claimAssertions;

    @GET
    @Path("/issuers/{uuid}")
    public Issuer readIssuerByUuid(UUID uuid) {
        var issuer = Issuer.<Issuer>findById(uuid);
        if (issuer == null)
            throw DomainException.notFound("Emisor no encontrado");
        return issuer;
    }

    @GET
    @Path("/badges/{uuid}")
    public BadgeClass readBadgeByUuid(UUID uuid) {
        var badge = BadgeClass.<BadgeClass>findById(uuid);
        if (badge == null)
            throw DomainException.notFound("Credencial no encontrada");
        return badge;
    }

    @GET
    @Path("/me/assertions")
    @Authenticated
    public PaginatedResponse<Assertion> readAssertions(@BeanParam @Valid PaginationRequestParams request) {
        var account = getCurrentSession.run();
        claimAssertions.run(account);
        return PageBuilder.of(Assertion.find("account", account), request);
    }

    @GET
    @Path("/assertions/{assertionUuid}")
    @Authenticated
    public Assertion readAssertionByUuid(UUID assertionUuid) {
        var account = getCurrentSession.run();
        var assertion = Assertion.<Assertion>findById(assertionUuid);
        if (assertion == null || !canAccessAssertion(account, assertion))
            throw DomainException.notFound("Acreditación no encontrada");
        return assertion;
    }

    @GET
    @Path("/assertions/{assertionUuid}/bakedimage")
    @Authenticated
    public Response readAssertionBakedImageByUuid(UUID assertionUuid) {
        var account = getCurrentSession.run();
        var assertion = Assertion.<Assertion>findById(assertionUuid);
        if (assertion == null || !canAccessAssertion(account, assertion))
            throw DomainException.notFound("Acreditación no encontrada");

        var contentType = assertion.badgeClass.image.contentType;
        var ext = switch (contentType) {
            case "image/png" -> ".png";
            case "image/svg+xml" -> ".svg";
            default -> throw DomainException.badRequest("Formato de imagen no soportado: " + contentType);
        };

        byte[] imageBaked;
        try {
            imageBaked = bakeImage.bake(assertion);
        } catch (DomainException e) {
            throw e;
        } catch (Exception e) {
            LOG.errorf(e, "Error horneando imagen para acreditación %s", assertionUuid);
            throw DomainException.badRequest("No se pudo generar la imagen horneada de la insignia");
        }

        var fileName = assertion.badgeClass.name.toLowerCase()
                .replaceAll("[^a-z0-9]", "-")
                .replaceAll("-+", "-")
                + ext;
        var encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return Response.ok(imageBaked)
                .header(HttpHeaders.CONTENT_TYPE, contentType)
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + fileName + "\"; filename*=UTF-8''" + encodedFileName)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .build();
    }

    private boolean canAccessAssertion(Account account, Assertion assertion) {
        if (Boolean.TRUE.equals(account.isSuperAdmin))
            return true;
        if (assertion.account != null && assertion.account.id.equals(account.id))
            return true;
        return IssuerMember.find(
                "account.id = ?1 and issuer.id = ?2",
                account.id,
                assertion.badgeClass.issuer.id).count() > 0;
    }
}
