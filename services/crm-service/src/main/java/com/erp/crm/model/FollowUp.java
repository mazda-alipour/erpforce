// FollowUp: scheduled follow-up note attached to a contact or lead.
package com.erp.crm.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "follow_ups")
public class FollowUp {

    @Id
    private String id;

    private String tenantId;

    private String relatedType;

    private String relatedId;

    private String note;

    private LocalDate dueDate;

    private boolean done;

    protected FollowUp() {
    }

    public FollowUp(String tenantId, String relatedType, String relatedId, String note, LocalDate dueDate) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.relatedType = relatedType;
        this.relatedId = relatedId;
        this.note = note;
        this.dueDate = dueDate;
        this.done = false;
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getRelatedType() {
        return relatedType;
    }

    public String getRelatedId() {
        return relatedId;
    }

    public String getNote() {
        return note;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public boolean isDone() {
        return done;
    }

    public void markDone() {
        this.done = true;
    }
}
