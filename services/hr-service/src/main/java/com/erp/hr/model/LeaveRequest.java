// LeaveRequest: employee leave with approval workflow.
package com.erp.hr.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "leave_requests")
public class LeaveRequest {

    @Id
    private String id;

    private String tenantId;

    private String employeeId;

    private LocalDate from;

    private LocalDate to;

    private String type;

    private String status;

    protected LeaveRequest() {
    }

    public LeaveRequest(String tenantId, String employeeId, LocalDate from, LocalDate to, String type) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.employeeId = employeeId;
        this.from = from;
        this.to = to;
        this.type = type;
        this.status = "PENDING";
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public LocalDate getFrom() {
        return from;
    }

    public LocalDate getTo() {
        return to;
    }

    public String getType() {
        return type;
    }

    public String getStatus() {
        return status;
    }

    public void approve() {
        this.status = "APPROVED";
    }

    public void reject() {
        this.status = "REJECTED";
    }

    public long days() {
        return java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
    }
}
