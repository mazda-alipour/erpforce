// FiscalYear: accounting period per tenant with open/closed lifecycle.
package com.erp.accounting.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "fiscal_years")
public class FiscalYear {

    @Id
    private String id;

    private String tenantId;

    private String title;

    private LocalDate startDate;

    private LocalDate endDate;

    private String status;

    protected FiscalYear() {
    }

    public FiscalYear(String tenantId, String title, LocalDate startDate, LocalDate endDate) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = "OPEN";
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public String getStatus() {
        return status;
    }

    public void close() {
        this.status = "CLOSED";
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }
}
