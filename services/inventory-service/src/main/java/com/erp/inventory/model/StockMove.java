// StockMove: single in/out movement of one product in one warehouse with an optional reference.
package com.erp.inventory.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_moves")
public class StockMove {

    @Id
    private String id;

    private String tenantId;

    private String productId;

    private String warehouseId;

    private String direction;

    private BigDecimal quantity;

    private String referenceType;

    private String referenceId;

    private Instant movedAt;

    protected StockMove() {
    }

    public StockMove(String tenantId, String productId, String warehouseId, String direction,
                     BigDecimal quantity, String referenceType, String referenceId) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.productId = productId;
        this.warehouseId = warehouseId;
        this.direction = direction;
        this.quantity = quantity;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.movedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getProductId() {
        return productId;
    }

    public String getWarehouseId() {
        return warehouseId;
    }

    public String getDirection() {
        return direction;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public Instant getMovedAt() {
        return movedAt;
    }
}
