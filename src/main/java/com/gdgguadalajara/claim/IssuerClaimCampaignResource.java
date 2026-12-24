package com.gdgguadalajara.claim;

import java.util.List;
import java.util.UUID;

import com.gdgguadalajara.claim.application.CreateClaimCampaign;
import com.gdgguadalajara.claim.application.GetClaimCampaignLive;
import com.gdgguadalajara.claim.application.UpdateClaimCampaignStatus;
import com.gdgguadalajara.claim.model.ClaimCampaign;
import com.gdgguadalajara.claim.model.dto.ClaimCampaignLiveResponse;
import com.gdgguadalajara.claim.model.dto.ClaimCampaignResponse;
import com.gdgguadalajara.claim.model.dto.CreateClaimCampaignRequest;
import com.gdgguadalajara.claim.model.dto.UpdateClaimCampaignStatusRequest;
import com.gdgguadalajara.membership.model.MemberRole;
import com.gdgguadalajara.security.annotations.OrgRole;

import io.quarkus.panache.common.Sort;
import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import lombok.RequiredArgsConstructor;

@Path("/api/v2/issuers/{issuerUuid}")
@RequiredArgsConstructor
public class IssuerClaimCampaignResource {

    private final CreateClaimCampaign createClaimCampaign;
    private final UpdateClaimCampaignStatus updateClaimCampaignStatus;
    private final GetClaimCampaignLive getClaimCampaignLive;

    @POST
    @Path("/badges/{badgeClassUuid}/campaigns")
    @Authenticated
    @OrgRole({ MemberRole.OWNER, MemberRole.ADMIN })
    public ClaimCampaignResponse create(UUID issuerUuid, UUID badgeClassUuid,
            @Valid CreateClaimCampaignRequest request) {
        return createClaimCampaign.run(issuerUuid, badgeClassUuid, request);
    }

    @GET
    @Path("/badges/{badgeClassUuid}/campaigns")
    @Authenticated
    @OrgRole({ MemberRole.OWNER, MemberRole.ADMIN })
    public List<ClaimCampaignResponse> list(UUID issuerUuid, UUID badgeClassUuid) {
        return ClaimCampaign.<ClaimCampaign>find(
                "badgeClass.id = ?1 and badgeClass.issuer.id = ?2",
                Sort.descending("createdAt"),
                badgeClassUuid,
                issuerUuid)
                .list()
                .stream()
                .map(ClaimCampaignResponse::fromEntity)
                .toList();
    }

    @PATCH
    @Path("/campaigns/{campaignId}/status")
    @Authenticated
    @OrgRole({ MemberRole.OWNER, MemberRole.ADMIN })
    public ClaimCampaignResponse updateStatus(UUID issuerUuid, UUID campaignId,
            @Valid UpdateClaimCampaignStatusRequest request) {
        return updateClaimCampaignStatus.run(issuerUuid, campaignId, request);
    }

    @GET
    @Path("/campaigns/{campaignId}/live")
    @Authenticated
    @OrgRole({ MemberRole.OWNER, MemberRole.ADMIN })
    public ClaimCampaignLiveResponse live(UUID issuerUuid, UUID campaignId) {
        return getClaimCampaignLive.run(issuerUuid, campaignId);
    }
}
