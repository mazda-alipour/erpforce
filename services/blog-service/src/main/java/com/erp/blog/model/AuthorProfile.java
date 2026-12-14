// AuthorProfile: who is allowed to write — official staff, or an approved contributor.
package com.erp.blog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "blog_authors")
public class AuthorProfile {

    public static final String STAFF = "STAFF";
    public static final String CONTRIBUTOR = "CONTRIBUTOR";
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String SUSPENDED = "SUSPENDED";

    @Id
    private String id;

    @Column(name = "user_id", nullable = false, unique = true)
    private String userId;

    @Column(name = "tenant_id")
    private String tenantId;

    @Column(nullable = false)
    private String kind = CONTRIBUTOR;

    @Column(nullable = false)
    private String status = PENDING;

    @Column(name = "display_name")
    private String displayName;

    @Column(length = 600)
    private String bio;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(name = "job_title")
    private String jobTitle;

    @Column(name = "website_url")
    private String websiteUrl;

    @Column(name = "twitter_handle")
    private String twitterHandle;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AuthorProfile() {
    }

    public AuthorProfile(String userId, String tenantId, String kind, String displayName) {
        this.id = UUID.randomUUID().toString();
        this.userId = userId;
        this.tenantId = tenantId;
        this.kind = kind;
        this.displayName = displayName;
        // Staff write immediately; contributors wait for an admin decision.
        this.status = STAFF.equals(kind) ? APPROVED : PENDING;
        if (APPROVED.equals(this.status)) {
            this.approvedAt = Instant.now();
        }
    }

    public boolean canWrite() {
        return APPROVED.equals(status);
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getKind() {
        return kind;
    }

    public String getStatus() {
        return status;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBio() {
        return bio;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public String getTwitterHandle() {
        return twitterHandle;
    }

    public String getLinkedinUrl() {
        return linkedinUrl;
    }

    public String getApprovedBy() {
        return approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void updateProfile(String displayName, String bio, String avatarUrl, String jobTitle,
                              String websiteUrl, String twitterHandle, String linkedinUrl) {
        this.displayName = displayName;
        this.bio = bio;
        this.avatarUrl = avatarUrl;
        this.jobTitle = jobTitle;
        this.websiteUrl = websiteUrl;
        this.twitterHandle = twitterHandle;
        this.linkedinUrl = linkedinUrl;
    }

    public void approve(String approverId) {
        this.status = APPROVED;
        this.approvedBy = approverId;
        this.approvedAt = Instant.now();
    }

    public void suspend() {
        this.status = SUSPENDED;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }
}
