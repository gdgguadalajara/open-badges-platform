package com.gdgguadalajara.assertion.model;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonRawValue;
import com.gdgguadalajara.account.model.Account;
import com.gdgguadalajara.badgeclass.model.BadgeClass;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "assertions", uniqueConstraints = {
        @UniqueConstraint(name = "uq_assertions_badge_recipient", columnNames = { "badge_class_id", "recipient_email" })
})
public class Assertion extends PanacheEntityBase {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false, updatable = false)
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "badge_class_id", nullable = false)
    public BadgeClass badgeClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id")
    public Account account;

    @Column(name = "recipient_email", nullable = false)
    public String recipientEmail;

    @Column(name = "json_payload", columnDefinition = "TEXT")
    @JsonRawValue
    public String jsonPayload;

    @Column(name = "html_payload", columnDefinition = "TEXT")
    @JsonIgnore
    public String htmlPayload;

    @Column(name = "is_public", nullable = false)
    public Boolean isPublic = true;

    @Column(name = "is_revoked", nullable = false)
    public Boolean isRevoked = false;

    @Column(name = "revocation_reason")
    public String revocationReason;

    @Column(name = "evidence")
    public String evidence = "";

    @CreationTimestamp
    @Column(name = "issued_on", nullable = false, updatable = false)
    public Instant issuedOn;
}
