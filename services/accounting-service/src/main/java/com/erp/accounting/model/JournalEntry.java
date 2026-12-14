// JournalEntry: a dated set of balanced debit/credit lines.
package com.erp.accounting.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "journal_entries")
public class JournalEntry {

    @Id
    private String id;

    private String tenantId;

    private String fiscalYearId;

    private Long number;

    private LocalDate date;

    private String description;

    private String status;

    private String source;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    private List<JournalLine> lines = new ArrayList<>();

    protected JournalEntry() {
    }

    public JournalEntry(String tenantId, String fiscalYearId, LocalDate date, String description, String source) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.fiscalYearId = fiscalYearId;
        this.date = date;
        this.description = description;
        this.source = source;
        this.status = "DRAFT";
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

    public Long getNumber() {
        return number;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public String getSource() {
        return source;
    }

    public List<JournalLine> getLines() {
        return lines;
    }

    public void addLine(JournalLine line) {
        lines.add(line);
    }

    public void setNumber(Long number) {
        this.number = number;
    }

    public void post(Long number) {
        this.number = number;
        this.status = "POSTED";
    }
}
