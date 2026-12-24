package com.gdgguadalajara.authentication;

import java.net.URI;

import com.gdgguadalajara.account.application.RegisterAccount;
import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.account.model.LinkedEmail;
import com.gdgguadalajara.account.model.dto.RegisterAccountRequest;
import com.gdgguadalajara.assertion.application.ClaimAssertions;
import com.gdgguadalajara.authentication.application.GetCurrentSession;
import com.gdgguadalajara.authentication.model.dto.MeResponse;
import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.membership.application.ClaimPendingMemberships;
import com.gdgguadalajara.membership.model.IssuerMember;

import io.quarkus.oidc.OidcSession;
import io.quarkus.security.Authenticated;
import io.smallrye.mutiny.Uni;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import lombok.AllArgsConstructor;

@Path("/api/auth")
@AllArgsConstructor
@Authenticated
public class AuthenticationResource {

    private final OidcSession oidcSession;
    private final GetCurrentSession getCurrentSession;
    private final RegisterAccount registerAccount;
    private final ClaimAssertions claimAssertions;
    private final ClaimPendingMemberships claimPendingMemberships;

    @GET
    @Path("/me")
    public MeResponse me() {
        var account = getCurrentSession.run();
        var memberships = IssuerMember.<IssuerMember>list("account", account);
        var emails = LinkedEmail.<LinkedEmail>list("account = ?1 and verified = true", account);
        return new MeResponse(account, memberships, emails.stream().map(e -> e.email).toList());
    }

    @POST
    @Path("/register")
    public Account register(@Valid RegisterAccountRequest request) {
        if (request.acceptedLegal() == null || !request.acceptedLegal())
            throw DomainException.badRequest("Debe aceptar los términos y condiciones");
        return registerAccount.run(request.name());
    }

    @GET
    @Path("/login")
    public Response login(@QueryParam("r") String redirect) {
        var safeRedirect = sanitizeRedirect(redirect, "/profile");
        try {
            var account = getCurrentSession.run();
            claimAssertions.run(account);
            claimPendingMemberships.run(account);
            return Response.seeOther(URI.create(safeRedirect)).build();
        } catch (Exception e) {
            return Response.seeOther(URI.create("/register")).build();
        }
    }

    @GET
    @Path("/logout")
    public Uni<Response> logout(@QueryParam("r") String redirect) {
        var safeRedirect = sanitizeRedirect(redirect, "/");
        return oidcSession.logout()
                .onItem().transform(
                        v -> Response.seeOther(URI.create(safeRedirect)).build());
    }

    private String sanitizeRedirect(String redirect, String fallback) {
        if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")
                && !redirect.contains("\r") && !redirect.contains("\n")) {
            return redirect;
        }
        return fallback;
    }
}
