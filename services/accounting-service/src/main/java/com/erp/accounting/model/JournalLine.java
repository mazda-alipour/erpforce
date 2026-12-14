// JournalLine: single debit or credit amount on one account with an optional party for subsidiary ledgers.
package com.erp.accounting.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "journal_lines")
public class JournalLine {

    @Id
    private String id;

    private String entryId;

    private String accountId;

    private BigDecimal debit;

    private BigDecimal credit;

    private String description;

    private String partyName;

    protected JournalLine() {
    }

    public JournalLine(String entryId, String accountId, BigDecimal debit, BigDecimal credit,
                       String description, String partyName) {
        this.id = UUID.randomUUID().toString();
        this.entryId = entryId;
        this.accountId = accountId;
        this.debit = debit == null ? BigDecimal.ZERO : debit;
        this.credit = credit == null ? BigDecimal.ZERO : credit;
        this.description = description;
        this.partyName = partyName;
    }

    public String getId() {
        return id;
    }

    public String getEntryId() {
        return entryId;
    }

    public String getAccountId() {
        return accountId;
    }

    public BigDecimal getDebit() {
        return debit;
    }

    public BigDecimal getCredit() {
        return credit;
    }

    public String getDescription() {
        return description;
    }

    public String getPartyName() {
        return partyName;
    }
}
