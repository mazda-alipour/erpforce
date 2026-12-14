// TicketMessage: one message inside a ticket from user, agent or support staff.
package com.erp.support.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ticket_messages")
public class TicketMessage {

    @Id
    private String id;

    private String ticketId;

    private String authorUserId;

    private String authorType;

    private String body;

    private Instant createdAt;

    protected TicketMessage() {
    }

    public TicketMessage(String ticketId, String authorUserId, String authorType, String body) {
        this.id = UUID.randomUUID().toString();
        this.ticketId = ticketId;
        this.authorUserId = authorUserId;
        this.authorType = authorType;
        this.body = body;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getAuthorUserId() {
        return authorUserId;
    }

    public String getAuthorType() {
        return authorType;
    }

    public String getBody() {
        return body;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
