// Tenant: isolated customer organization owning all business data.
package com.erp.auth.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tenants")
public class Tenant {

    @Id
    private String id;

    private String name;

    private String status;

    private Instant createdAt;

    protected Tenant() {
    }

    public Tenant(String name) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.status = "ACTIVE";
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
