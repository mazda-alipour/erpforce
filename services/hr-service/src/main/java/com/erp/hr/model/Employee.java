// Employee: HR master record with salary information.
package com.erp.hr.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "employees")
public class Employee {

    @Id
    private String id;

    private String tenantId;

    private String fullName;

    private String nationalId;

    private String phone;

    private LocalDate hireDate;

    private BigDecimal baseSalary;

    private String status;

    protected Employee() {
    }

    public Employee(String tenantId, String fullName, String nationalId, String phone,
                    LocalDate hireDate, BigDecimal baseSalary) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.fullName = fullName;
        this.nationalId = nationalId;
        this.phone = phone;
        this.hireDate = hireDate;
        this.baseSalary = baseSalary;
        this.status = "ACTIVE";
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getNationalId() {
        return nationalId;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public BigDecimal getBaseSalary() {
        return baseSalary;
    }

    public String getStatus() {
        return status;
    }

    public void terminate() {
        this.status = "TERMINATED";
    }
}
