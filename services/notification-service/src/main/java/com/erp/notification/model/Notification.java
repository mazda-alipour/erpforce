// Notification: delivery record for one SMS, email or in-app message with its outcome.
package com.erp.notification.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    private String id;

    private String tenantId;

    private String channel;

    private String recipient;

    private String subject;

    private String body;

    private String status;

    private String error;

    private Instant createdAt;

    private Instant sentAt;

    protected Notification() {
    }

    public Notification(String tenantId, String channel, String recipient, String subject, String body) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.channel = channel;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.status = "PENDING";
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getChannel() {
        return channel;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public String getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public void markSent() {
        this.status = "SENT";
        this.sentAt = Instant.now();
    }

    public void markFailed(String error) {
        this.status = "FAILED";
        this.error = error;
    }
}
