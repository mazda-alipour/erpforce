// PriceList: named price book entries per product.
package com.erp.trade.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "price_lists")
public class PriceList {

    @Id
    private String id;

    private String tenantId;

    private String name;

    protected PriceList() {
    }

    public PriceList(String tenantId, String name) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }
}
