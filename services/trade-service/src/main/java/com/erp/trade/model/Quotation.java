// Quotation: pre-sale offer with lines and acceptance lifecycle.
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
@Table(name = "quotations")
public class Quotation {

    @Id
    private String id;

    private String tenantId;

    private Long number;

    private String partyName;

    private LocalDate date;

    private String status;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    private List<QuotationLine> lines = new ArrayList<>();

    protected Quotation() {
    }

    public Quotation(String tenantId, String partyName, LocalDate date) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.partyName = partyName;
        this.date = date;
        this.status = "DRAFT";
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

    public String getPartyName() {
        return partyName;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getStatus() {
        return status;
    }

    public List<QuotationLine> getLines() {
        return lines;
    }

    public void addLine(QuotationLine line) {
        lines.add(line);
    }

    public void setNumber(Long number) {
        this.number = number;
    }

    public void send() {
        this.status = "SENT";
    }

    public void accept() {
        this.status = "ACCEPTED";
    }

    public void reject() {
        this.status = "REJECTED";
    }

    public BigDecimal total() {
        return lines.stream().map(QuotationLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
