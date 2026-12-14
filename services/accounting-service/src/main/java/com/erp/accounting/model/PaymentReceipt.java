// PaymentReceipt: money moving in (receipt) or out (payment) with its auto journal link.
package com.erp.accounting.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "payment_receipts")
public class PaymentReceipt {

    @Id
    private String id;

    private String tenantId;

    private String fiscalYearId;

    private String type;

    private Long number;

    private LocalDate date;

    private String partyName;

    private BigDecimal amount;

    private String bankAccountId;

    private String invoiceId;

    private String description;

    private String journalEntryId;

    protected PaymentReceipt() {
    }

    public PaymentReceipt(String tenantId, String fiscalYearId, String type, LocalDate date, String partyName,
                          BigDecimal amount, String bankAccountId, String invoiceId, String description) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.fiscalYearId = fiscalYearId;
        this.type = type;
        this.date = date;
        this.partyName = partyName;
        this.amount = amount;
        this.bankAccountId = bankAccountId;
        this.invoiceId = invoiceId;
        this.description = description;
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

    public String getType() {
        return type;
    }

    public Long getNumber() {
        return number;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getPartyName() {
        return partyName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getBankAccountId() {
        return bankAccountId;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public String getDescription() {
        return description;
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
}
