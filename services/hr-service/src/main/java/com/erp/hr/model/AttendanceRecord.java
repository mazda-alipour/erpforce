// AttendanceRecord: one worked day with check-in and check-out times.
package com.erp.hr.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "attendance_records")
public class AttendanceRecord {

    @Id
    private String id;

    private String tenantId;

    private String employeeId;

    private LocalDate date;

    private LocalTime checkIn;

    private LocalTime checkOut;

    protected AttendanceRecord() {
    }

    public AttendanceRecord(String tenantId, String employeeId, LocalDate date,
                            LocalTime checkIn, LocalTime checkOut) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.employeeId = employeeId;
        this.date = date;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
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

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getCheckIn() {
        return checkIn;
    }

    public LocalTime getCheckOut() {
        return checkOut;
    }

    public java.time.Duration worked() {
        if (checkIn == null || checkOut == null || checkOut.isBefore(checkIn)) {
            return java.time.Duration.ZERO;
        }
        return java.time.Duration.between(checkIn, checkOut);
    }
}
