package com.gdgguadalajara.claim;

import com.gdgguadalajara.claim.application.GetPublicClaimPreview;
import com.gdgguadalajara.claim.model.dto.PublicClaimPreviewResponse;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import lombok.RequiredArgsConstructor;

@Path("/api/v2/claims")
@RequiredArgsConstructor
public class PublicClaimResource {

    private final GetPublicClaimPreview getPublicClaimPreview;

    @GET
    @Path("/{code}")
    public PublicClaimPreviewResponse preview(String code) {
        return getPublicClaimPreview.run(code);
    }
}
