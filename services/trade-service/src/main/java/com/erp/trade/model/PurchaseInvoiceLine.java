// PurchaseInvoiceLine: one product line of a purchase invoice.
package com.erp.trade.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "purchase_invoice_lines")
public class PurchaseInvoiceLine {

    @Id
    private String id;

    private String productId;

    private String sku;

    private String name;

    private BigDecimal quantity;

    private BigDecimal unitPrice;

    protected PurchaseInvoiceLine() {
    }

    public PurchaseInvoiceLine(String productId, String sku, String name, BigDecimal quantity, BigDecimal unitPrice) {
        this.id = UUID.randomUUID().toString();
        this.productId = productId;
        this.sku = sku;
        this.name = name;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public String getId() {
        return id;
    }

    public String getProductId() {
        return productId;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal lineTotal() {
        return quantity.multiply(unitPrice);
    }
}
