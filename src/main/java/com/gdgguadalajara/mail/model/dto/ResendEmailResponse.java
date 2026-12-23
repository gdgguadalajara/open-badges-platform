package com.gdgguadalajara.mail.model.dto;

import java.time.Instant;
import java.util.UUID;

import com.gdgguadalajara.mail.model.EmailDeliveryStatus;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record ResendEmailResponse(
        UUID assertionId,
        EmailDeliveryStatus status,
        int attemptCount,
        Instant lastAttemptAt,
        String lastError) {
}
