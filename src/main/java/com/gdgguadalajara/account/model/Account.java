package com.gdgguadalajara.account.model;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "accounts")
public class Account extends PanacheEntityBase {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false, updatable = false)
    public UUID id;

    @Column(name = "email", unique = true)
    public String email;

    @Column(name = "full_name", nullable = false)
    public String fullName;

    @Column(name = "company", length = 120)
    public String company;

    @Column(name = "job_title", length = 120)
    public String jobTitle;

    @Column(name = "website_url", length = 255)
    public String websiteUrl;

    @Column(name = "github_url", length = 255)
    public String githubUrl;

    @Column(name = "gitlab_url", length = 255)
    public String gitlabUrl;

    @Column(name = "linkedin_url", length = 255)
    public String linkedinUrl;

    @Column(name = "stackoverflow_url", length = 255)
    public String stackoverflowUrl;

    @JsonProperty("xUrl")
    @Column(name = "x_url", length = 255)
    public String xUrl;

    public String getXUrl() {
        return this.xUrl;
    }

    @Column(name = "avatar_image_id")
    public UUID avatarImageId;

    @Column(name = "is_super_admin", nullable = false)
    public Boolean isSuperAdmin = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt;
}
