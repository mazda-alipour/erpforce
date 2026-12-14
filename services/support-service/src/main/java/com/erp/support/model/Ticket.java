// Ticket: support conversation with the AI assistant or human support.
package com.erp.support.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    private String id;

    private String tenantId;

    private String userId;

    private String subject;

    private String priority;

    private String status;

    private Instant createdAt;

    protected Ticket() {
    }

    public Ticket(String tenantId, String userId, String subject, String priority) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.userId = userId;
        this.subject = subject;
        this.priority = priority == null ? "NORMAL" : priority;
        this.status = "OPEN";
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getUserId() {
        return userId;
    }

    public String getSubject() {
        return subject;
    }

    public String getPriority() {
        return priority;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void answer() {
        this.status = "ANSWERED";
    }

    public void close() {
        this.status = "CLOSED";
    }
}
