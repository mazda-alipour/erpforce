// PurchaseInvoice: confirmed purchase document with cross-service effect tracking.
package com.erp.trade.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "purchase_invoices")
public class PurchaseInvoice {

    @Id
    private String id;

    private String tenantId;

    private Long number;

    private String supplierId;

    private String supplierName;

    private LocalDate date;

    private BigDecimal tax;

    private String warehouseId;

    private String status;

    private String effectsStatus;

    private String effectsError;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PurchaseInvoiceLine> lines = new ArrayList<>();

    protected PurchaseInvoice() {
    }

    public PurchaseInvoice(String tenantId, String supplierId, String supplierName, LocalDate date,
                           BigDecimal tax, String warehouseId) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.date = date;
        this.tax = tax == null ? BigDecimal.ZERO : tax;
        this.warehouseId = warehouseId;
        this.status = "DRAFT";
        this.effectsStatus = "PENDING";
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public Long getNumber() {
        return number;
    }

    public String getSupplierId() {
        return supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getTax() {
        return tax;
    }

    public String getWarehouseId() {
        return warehouseId;
    }

    public String getStatus() {
        return status;
    }

    public String getEffectsStatus() {
        return effectsStatus;
    }

    public String getEffectsError() {
        return effectsError;
    }

    public List<PurchaseInvoiceLine> getLines() {
        return lines;
    }

    public void addLine(PurchaseInvoiceLine line) {
        lines.add(line);
    }

    public void setNumber(Long number) {
        this.number = number;
    }

    public void confirm() {
        this.status = "CONFIRMED";
        this.effectsStatus = "DONE";
    }

    public void markEffectsFailed(String error) {
        this.effectsStatus = "FAILED";
        this.effectsError = error;
    }

    public BigDecimal subtotal() {
        return lines.stream().map(PurchaseInvoiceLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal total() {
        return subtotal().add(tax);
    }
}
