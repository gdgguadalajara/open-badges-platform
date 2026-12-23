package com.gdgguadalajara.mail.model;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.gdgguadalajara.assertion.model.Assertion;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "email_deliveries")
public class EmailDelivery extends PanacheEntityBase {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false, updatable = false)
    public UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assertion_id", nullable = false, unique = true)
    public Assertion assertion;

    @Column(name = "provider_message_id")
    public String providerMessageId;

    @Column(name = "recipient_email_hash", nullable = false)
    public String recipientEmailHash;

    @Column(name = "recipient_hint")
    public String recipientHint;

    @Column(name = "recipient_email_raw")
    public String recipientEmailRaw;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    public EmailDeliveryStatus status = EmailDeliveryStatus.QUEUED;

    @Column(name = "last_error", columnDefinition = "TEXT")
    public String lastError;

    @Column(name = "attempt_count", nullable = false)
    public int attemptCount = 0;

    @Column(name = "last_attempt_at")
    public Instant lastAttemptAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt;

    public static String maskEmail(String email) {
        if (email == null || !email.contains("@"))
            return null;
        var parts = email.split("@", 2);
        var local = parts[0];
        var domain = parts[1];
        if (local.length() <= 2)
            return local.charAt(0) + "***@" + domain;
        return local.substring(0, 2) + "***@" + domain;
    }
}
