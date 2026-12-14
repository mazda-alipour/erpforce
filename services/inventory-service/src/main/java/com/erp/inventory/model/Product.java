// Product: sellable or stockable item with unique SKU per tenant.
package com.erp.inventory.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "products")
public class Product {

    @Id
    private String id;

    private String tenantId;

    @Column(nullable = false)
    private String sku;

    @Column(nullable = false)
    private String name;

    private String barcode;

    private String unit;

    private BigDecimal salePrice;

    private boolean active;

    protected Product() {
    }

    public Product(String tenantId, String sku, String name, String barcode, String unit, BigDecimal salePrice) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.sku = sku;
        this.name = name;
        this.barcode = barcode;
        this.unit = unit == null ? "عدد" : unit;
        this.salePrice = salePrice == null ? BigDecimal.ZERO : salePrice;
        this.active = true;
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getBarcode() {
        return barcode;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getSalePrice() {
        return salePrice;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
