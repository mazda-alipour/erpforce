// Subscription: one tenant's active plan with renewal tracking.
package com.erp.billing.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    private String id;

    private String tenantId;

    private String planCode;

    private String status;

    private Instant startedAt;

    private Instant renewsAt;

    protected Subscription() {
    }

    public Subscription(String tenantId, String planCode, Instant renewsAt) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.planCode = planCode;
        this.status = "ACTIVE";
        this.startedAt = Instant.now();
        this.renewsAt = renewsAt;
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getPlanCode() {
        return planCode;
    }

    public String getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getRenewsAt() {
        return renewsAt;
    }

    public void cancel() {
        this.status = "CANCELLED";
    }
}
