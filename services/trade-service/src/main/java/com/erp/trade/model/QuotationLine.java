// QuotationLine: one product line of a quotation.
package com.erp.trade.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "quotation_lines")
public class QuotationLine {

    @Id
    private String id;

    private String sku;

    private String name;

    private BigDecimal quantity;

    private BigDecimal unitPrice;

    protected QuotationLine() {
    }

    public QuotationLine(String sku, String name, BigDecimal quantity, BigDecimal unitPrice) {
        this.id = UUID.randomUUID().toString();
        this.sku = sku;
        this.name = name;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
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
