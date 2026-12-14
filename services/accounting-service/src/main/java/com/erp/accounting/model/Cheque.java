// Cheque: received or issued cheque with its lifecycle and clearance journal link.
package com.erp.accounting.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "cheques")
public class Cheque {

    @Id
    private String id;

    private String tenantId;

    private String fiscalYearId;

    private String direction;

    private String chequeNumber;

    private String bankName;

    private LocalDate dueDate;

    private BigDecimal amount;

    private String partyName;

    private String status;

    private String bankAccountId;

    private String journalEntryId;

    protected Cheque() {
    }

    public Cheque(String tenantId, String fiscalYearId, String direction, String chequeNumber, String bankName,
                  LocalDate dueDate, BigDecimal amount, String partyName) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.fiscalYearId = fiscalYearId;
        this.direction = direction;
        this.chequeNumber = chequeNumber;
        this.bankName = bankName;
        this.dueDate = dueDate;
        this.amount = amount;
        this.partyName = partyName;
        this.status = direction.equals("RECEIVED") ? "IN_HAND" : "ISSUED";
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

    public String getDirection() {
        return direction;
    }

    public String getChequeNumber() {
        return chequeNumber;
    }

    public String getBankName() {
        return bankName;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getPartyName() {
        return partyName;
    }

    public String getStatus() {
        return status;
    }

    public String getBankAccountId() {
        return bankAccountId;
    }

    public String getJournalEntryId() {
        return journalEntryId;
    }

    public void deposit(String bankAccountId) {
        this.status = "DEPOSITED";
        this.bankAccountId = bankAccountId;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void linkJournal(String journalEntryId) {
        this.journalEntryId = journalEntryId;
    }

    public boolean received() {
        return direction.equals("RECEIVED");
    }
}
