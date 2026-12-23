package com.gdgguadalajara.claim;

import com.gdgguadalajara.claim.application.RedeemClaimCampaign;
import com.gdgguadalajara.claim.model.dto.RedeemClaimRequest;
import com.gdgguadalajara.claim.model.dto.RedeemClaimResponse;

import io.quarkus.security.Authenticated;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import lombok.RequiredArgsConstructor;

@Path("/api/me/claims")
@Authenticated
@RequiredArgsConstructor
public class MyClaimResource {

    private final RedeemClaimCampaign redeemClaimCampaign;

    @POST
    @Path("/{code}/redeem")
    public RedeemClaimResponse redeem(String code, RedeemClaimRequest request) {
        return redeemClaimCampaign.run(code, request);
    }
}
