// Warehouse: physical or logical stock location.
package com.erp.inventory.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "warehouses")
public class Warehouse {

    @Id
    private String id;

    private String tenantId;

    private String code;

    private String name;

    protected Warehouse() {
    }

    public Warehouse(String tenantId, String code, String name) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.code = code;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }
}
