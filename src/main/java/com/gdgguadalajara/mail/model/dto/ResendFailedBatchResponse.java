package com.gdgguadalajara.mail.model.dto;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record ResendFailedBatchResponse(
        int totalFailed,
        int resentCount,
        int skippedCount) {
}
