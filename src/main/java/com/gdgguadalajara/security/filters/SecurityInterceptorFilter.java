package com.gdgguadalajara.security.filters;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.membership.model.IssuerMember;
import com.gdgguadalajara.membership.model.MemberRole;
import com.gdgguadalajara.security.annotations.SecuredAction;

import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.Provider;

@SecuredAction
@Provider
@Priority(Priorities.AUTHORIZATION)
public class SecurityInterceptorFilter implements ContainerRequestFilter {

    @Inject
    SecurityIdentity identity;

    @Context
    ResourceInfo resourceInfo;

    @Context
    UriInfo uriInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String email = identity.getPrincipal().getName();
        Account user = Account.find("email", email).firstResult();
        if (user == null) {
            abort(requestContext, Response.Status.UNAUTHORIZED, "Usuario no registrado");
            return;
        }
        if (Boolean.TRUE.equals(user.isSuperAdmin))
            return;

        String issuerUuidStr = uriInfo.getPathParameters().getFirst("issuerUuid");
        if (issuerUuidStr == null) {
            abort(requestContext, Response.Status.BAD_REQUEST, "ID de organización faltante en la ruta");
            return;
        }
        UUID issuerUuid;
        try {
            issuerUuid = UUID.fromString(issuerUuidStr);
        } catch (IllegalArgumentException e) {
            abort(requestContext, Response.Status.BAD_REQUEST, "Identificador de organización inválido");
            return;
        }

        IssuerMember membership = IssuerMember.find("account.id = ?1 and issuer.id = ?2",
                user.id, issuerUuid).firstResult();
        if (membership == null || !hasRequiredRole(membership.role)) {
            abort(requestContext, Response.Status.FORBIDDEN,
                    "No tienes permisos para realizar esta acción en esta comunidad");
        }
    }

    private boolean hasRequiredRole(MemberRole userRole) {
        SecuredAction annotation = resourceInfo.getResourceMethod().getAnnotation(SecuredAction.class);
        if (annotation == null)
            annotation = resourceInfo.getResourceClass().getAnnotation(SecuredAction.class);
        return annotation != null && Arrays.asList(annotation.value()).contains(userRole);
    }

    private void abort(ContainerRequestContext context, Response.Status status, String message) {
        context.abortWith(Response.status(status)
                .entity(Map.of("message", message))
                .type(MediaType.APPLICATION_JSON)
                .build());
    }
}
