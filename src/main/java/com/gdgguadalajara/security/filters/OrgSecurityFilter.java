package com.gdgguadalajara.security.filters;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.membership.model.IssuerMember;
import com.gdgguadalajara.membership.model.MemberRole;
import com.gdgguadalajara.security.annotations.OrgRole;

import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.Provider;
import lombok.RequiredArgsConstructor;

@OrgRole({})
@Provider
@Priority(Priorities.AUTHORIZATION)
@RequiredArgsConstructor
public class OrgSecurityFilter implements ContainerRequestFilter {

    private final SecurityIdentity identity;

    @Context
    ResourceInfo resourceInfo;

    @Context
    UriInfo uriInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        var issuerParam = uriInfo.getPathParameters().getFirst("issuerUuid");
        if (issuerParam == null) {
            abort(requestContext, Response.Status.BAD_REQUEST, "Emisor no encontrado");
            return;
        }
        UUID issuerId;
        try {
            issuerId = UUID.fromString(issuerParam);
        } catch (IllegalArgumentException e) {
            abort(requestContext, Response.Status.BAD_REQUEST, "Identificador de organización inválido");
            return;
        }

        var userEmail = identity.getPrincipal().getName();
        Account currentUser = Account.find("email", userEmail).firstResult();
        if (currentUser == null) {
            abort(requestContext, Response.Status.UNAUTHORIZED, "Usuario no registrado");
            return;
        }
        if (Boolean.TRUE.equals(currentUser.isSuperAdmin))
            return;

        var membership = IssuerMember.<IssuerMember>find(
                "account.id = ?1 and issuer.id = ?2",
                currentUser.id, issuerId).firstResult();
        if (membership == null || !isRoleAllowed(membership.role))
            abort(requestContext, Response.Status.FORBIDDEN,
                    "No tienes permisos suficientes en esta organización.");
    }

    private boolean isRoleAllowed(MemberRole userRole) {
        OrgRole annotation = resourceInfo.getResourceMethod().getAnnotation(OrgRole.class);
        if (annotation == null)
            annotation = resourceInfo.getResourceClass().getAnnotation(OrgRole.class);
        return annotation != null && Arrays.asList(annotation.value()).contains(userRole);
    }

    private void abort(ContainerRequestContext context, Response.Status status, String message) {
        context.abortWith(Response.status(status)
                .entity(Map.of("message", message))
                .type(MediaType.APPLICATION_JSON)
                .build());
    }
}
