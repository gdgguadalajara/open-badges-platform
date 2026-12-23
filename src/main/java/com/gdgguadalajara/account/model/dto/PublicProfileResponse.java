package com.gdgguadalajara.account.model.dto;

import java.util.UUID;

public record PublicProfileResponse(
        UUID accountUuid,
        String fullName,
        String company,
        String jobTitle,
        String websiteUrl,
        String githubUrl,
        String gitlabUrl,
        String linkedinUrl,
        String stackoverflowUrl,
        String xUrl,
        String avatarUrl,
        Long totalPublic) {

}
