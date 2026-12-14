// Invoice: sales or purchase invoice with its auto-generated journal link.
package com.erp.accounting.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    private String id;

    private String tenantId;

    private String fiscalYearId;

    private String invoiceType;

    private Long number;

    private String partyName;

    private LocalDate date;

    private BigDecimal subtotal;

    private BigDecimal tax;

    private BigDecimal total;

    private String status;

    private String journalEntryId;

    protected Invoice() {
    }

    public Invoice(String tenantId, String fiscalYearId, String invoiceType, String partyName,
                   LocalDate date, BigDecimal subtotal, BigDecimal tax) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.fiscalYearId = fiscalYearId;
        this.invoiceType = invoiceType;
        this.partyName = partyName;
        this.date = date;
        this.subtotal = subtotal;
        this.tax = tax == null ? BigDecimal.ZERO : tax;
        this.total = subtotal.add(this.tax);
        this.status = "ISSUED";
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getFiscalYearId() {
        return fiscalYearId;
    }

    public String getInvoiceType() {
        return invoiceType;
    }

    public Long getNumber() {
        return number;
    }

    public String getPartyName() {
        return partyName;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getTax() {
        return tax;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getStatus() {
        return status;
    }

    public String getJournalEntryId() {
        return journalEntryId;
    }

    public void setNumber(Long number) {
        this.number = number;
    }

    public void linkJournal(String journalEntryId) {
        this.journalEntryId = journalEntryId;
    }

    public void applyPayment(BigDecimal amount) {
        java.math.BigDecimal paid = amount == null ? BigDecimal.ZERO : amount;
        this.status = paid.compareTo(total) >= 0 ? "PAID" : "PARTIAL";
    }
}
