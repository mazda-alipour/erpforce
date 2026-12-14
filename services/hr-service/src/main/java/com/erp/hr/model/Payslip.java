// Payslip: monthly pay calculation per employee.
package com.erp.hr.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "payslips")
public class Payslip {

    @Id
    private String id;

    private String tenantId;

    private String employeeId;

    private int year;

    private int month;

    private BigDecimal baseSalary;

    private BigDecimal overtime;

    private BigDecimal deductions;

    private BigDecimal netPay;

    protected Payslip() {
    }

    public Payslip(String tenantId, String employeeId, int year, int month,
                   BigDecimal baseSalary, BigDecimal overtime, BigDecimal deductions) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.employeeId = employeeId;
        this.year = year;
        this.month = month;
        this.baseSalary = baseSalary;
        this.overtime = overtime == null ? BigDecimal.ZERO : overtime;
        this.deductions = deductions == null ? BigDecimal.ZERO : deductions;
        this.netPay = baseSalary.add(this.overtime).subtract(this.deductions);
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

    public int getYear() {
        return year;
    }

    public int getMonth() {
        return month;
    }

    public BigDecimal getBaseSalary() {
        return baseSalary;
    }

    public BigDecimal getOvertime() {
        return overtime;
    }

    public BigDecimal getDeductions() {
        return deductions;
    }

    public BigDecimal getNetPay() {
        return netPay;
    }
}
