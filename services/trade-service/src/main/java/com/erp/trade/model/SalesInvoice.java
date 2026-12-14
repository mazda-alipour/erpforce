// SalesInvoice: confirmed sales document with cross-service effect tracking.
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
@Table(name = "sales_invoices")
public class SalesInvoice {

    @Id
    private String id;

    private String tenantId;

    private Long number;

    private String customerId;

    private String customerName;

    private LocalDate date;

    private BigDecimal tax;

    private String warehouseId;

    private String status;

    private String effectsStatus;

    private String effectsError;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SalesInvoiceLine> lines = new ArrayList<>();

    protected SalesInvoice() {
    }

    public SalesInvoice(String tenantId, String customerId, String customerName, LocalDate date,
                        BigDecimal tax, String warehouseId) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.customerId = customerId;
        this.customerName = customerName;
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

    public String getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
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

    public List<SalesInvoiceLine> getLines() {
        return lines;
    }

    public void addLine(SalesInvoiceLine line) {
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
        return lines.stream().map(SalesInvoiceLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal total() {
        return subtotal().add(tax);
    }
}
