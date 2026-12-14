// Referral: routing of a letter between users with a note.
package com.erp.office.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "referrals")
public class Referral {

    @Id
    private String id;

    private String tenantId;

    private String letterId;

    private String fromUserId;

    private String toUserId;

    private String note;

    private String status;

    private Instant createdAt;

    protected Referral() {
    }

    public Referral(String tenantId, String letterId, String fromUserId, String toUserId, String note) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.letterId = letterId;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.note = note;
        this.status = "PENDING";
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getLetterId() {
        return letterId;
    }

    public String getFromUserId() {
        return fromUserId;
    }

    public String getToUserId() {
        return toUserId;
    }

    public String getNote() {
        return note;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void complete() {
        this.status = "DONE";
    }
}
