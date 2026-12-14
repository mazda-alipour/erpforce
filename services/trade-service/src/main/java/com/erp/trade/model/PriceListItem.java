// PriceListItem: one product price inside a price list.
package com.erp.trade.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "price_list_items")
public class PriceListItem {

    @Id
    private String id;

    private String priceListId;

    private String sku;

    private BigDecimal price;

    protected PriceListItem() {
    }

    public PriceListItem(String priceListId, String sku, BigDecimal price) {
        this.id = UUID.randomUUID().toString();
        this.priceListId = priceListId;
        this.sku = sku;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public String getPriceListId() {
        return priceListId;
    }

    public String getSku() {
        return sku;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
