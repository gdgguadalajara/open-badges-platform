package com.gdgguadalajara.membership;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.membership.application.CreateIssuerMember;
import com.gdgguadalajara.membership.application.RemoveIssuerMember;
import com.gdgguadalajara.membership.application.UpdateIssuerMember;
import com.gdgguadalajara.membership.model.MemberRole;
import com.gdgguadalajara.membership.model.PendingMembership;
import com.gdgguadalajara.membership.model.dto.CreateIssuerMemberRequest;
import com.gdgguadalajara.membership.model.dto.MemberCreationResponse;
import com.gdgguadalajara.membership.model.dto.PendingMembershipResponse;
import com.gdgguadalajara.security.annotations.SecuredAction;

import io.quarkus.panache.common.Sort;
import io.quarkus.security.Authenticated;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import lombok.RequiredArgsConstructor;

@Path("/api/memberships")
@RequiredArgsConstructor
public class MembershipResource {

    private final CreateIssuerMember createIssuerMember;
    private final UpdateIssuerMember updateIssuerMember;
    private final RemoveIssuerMember removeIssuerMember;

    @POST
    @Path("/issuers/{issuerUuid}/accounts")
    @Authenticated
    @SecuredAction({ MemberRole.OWNER })
    public MemberCreationResponse create(UUID issuerUuid, @Valid CreateIssuerMemberRequest request) {
        return createIssuerMember.run(issuerUuid, request);
    }

    @PUT
    @Path("/issuers/{issuerUuid}/accounts/{accountUuid}")
    @Authenticated
    @SecuredAction({ MemberRole.OWNER })
    public void update(UUID issuerUuid, UUID accountUuid, @Valid CreateIssuerMemberRequest request) {
        updateIssuerMember.run(issuerUuid, accountUuid, request.role());
    }

    @DELETE
    @Path("/issuers/{issuerUuid}/accounts/{accountUuid}")
    @Authenticated
    @SecuredAction({ MemberRole.OWNER })
    public void remove(UUID issuerUuid, UUID accountUuid) {
        removeIssuerMember.run(issuerUuid, accountUuid);
    }

    @GET
    @Path("/issuers/{issuerUuid}/invitations")
    @Authenticated
    @SecuredAction({ MemberRole.OWNER })
    public List<PendingMembershipResponse> listInvitations(UUID issuerUuid) {
        return PendingMembership.<PendingMembership>find(
                "issuer.id = ?1 and expiresAt > ?2",
                Sort.descending("createdAt"),
                issuerUuid,
                Instant.now())
                .list()
                .stream()
                .map(PendingMembershipResponse::fromEntity)
                .toList();
    }

    @DELETE
    @Path("/issuers/{issuerUuid}/invitations/{invitationId}")
    @Authenticated
    @SecuredAction({ MemberRole.OWNER })
    @Transactional
    public void cancelInvitation(UUID issuerUuid, UUID invitationId) {
        var invite = PendingMembership.<PendingMembership>findById(invitationId);
        if (invite == null || !invite.issuer.id.equals(issuerUuid))
            throw DomainException.notFound("Invitación no encontrada");
        invite.delete();
    }
}
