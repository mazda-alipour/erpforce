// HrService: employees, attendance, leave approvals and payslip generation.
package com.erp.hr.service;

import com.erp.hr.model.AttendanceRecord;
import com.erp.hr.model.Employee;
import com.erp.hr.model.LeaveRequest;
import com.erp.hr.model.Payslip;
import com.erp.hr.repository.AttendanceRepository;
import com.erp.hr.repository.EmployeeRepository;
import com.erp.hr.repository.LeaveRepository;
import com.erp.hr.repository.PayslipRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ConflictException;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class HrService {

    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final LeaveRepository leaves;
    private final PayslipRepository payslips;

    public HrService(EmployeeRepository employees, AttendanceRepository attendance,
                     LeaveRepository leaves, PayslipRepository payslips) {
        this.employees = employees;
        this.attendance = attendance;
        this.leaves = leaves;
        this.payslips = payslips;
    }

    public Employee hire(String tenantId, String fullName, String nationalId, String phone,
                         LocalDate hireDate, BigDecimal baseSalary) {
        return employees.save(new Employee(tenantId, fullName, nationalId, phone, hireDate, baseSalary));
    }

    public Employee terminate(String tenantId, String id) {
        Employee employee = require(tenantId, id);
        employee.terminate();
        return employees.save(employee);
    }

    public Employee require(String tenantId, String id) {
        return employees.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("employee not found"));
    }

    public List<Employee> list(String tenantId) {
        return employees.findByTenantId(tenantId);
    }

    public AttendanceRecord recordAttendance(String tenantId, String employeeId, LocalDate date,
                                             LocalTime checkIn, LocalTime checkOut) {
        require(tenantId, employeeId);
        if (checkOut.isBefore(checkIn)) {
            throw new BadRequestException("check-out is before check-in");
        }
        return attendance.save(new AttendanceRecord(tenantId, employeeId, date, checkIn, checkOut));
    }

    public List<AttendanceRecord> attendanceOf(String tenantId, String employeeId) {
        require(tenantId, employeeId);
        return attendance.findByTenantIdAndEmployeeIdOrderByDateDesc(tenantId, employeeId);
    }

    public LeaveRequest requestLeave(String tenantId, String employeeId, LocalDate from, LocalDate to, String type) {
        require(tenantId, employeeId);
        if (to.isBefore(from)) {
            throw new BadRequestException("leave end is before start");
        }
        return leaves.save(new LeaveRequest(tenantId, employeeId, from, to, type));
    }

    public LeaveRequest approveLeave(String tenantId, String id) {
        LeaveRequest leave = requireLeave(tenantId, id);
        if (!"PENDING".equals(leave.getStatus())) {
            throw new ConflictException("leave request already decided");
        }
        leave.approve();
        return leaves.save(leave);
    }

    public LeaveRequest rejectLeave(String tenantId, String id) {
        LeaveRequest leave = requireLeave(tenantId, id);
        if (!"PENDING".equals(leave.getStatus())) {
            throw new ConflictException("leave request already decided");
        }
        leave.reject();
        return leaves.save(leave);
    }

    public Payslip generatePayslip(String tenantId, String employeeId, int year, int month,
                                   BigDecimal overtime, BigDecimal deductions) {
        Employee employee = require(tenantId, employeeId);
        payslips.findByTenantIdAndEmployeeIdAndYearAndMonth(tenantId, employeeId, year, month)
                .ifPresent(existing -> {
                    throw new ConflictException("payslip already exists for this month");
                });
        return payslips.save(new Payslip(tenantId, employeeId, year, month,
                employee.getBaseSalary(), overtime, deductions));
    }

    public List<Payslip> payslipsOf(String tenantId, String employeeId) {
        require(tenantId, employeeId);
        return payslips.findByTenantIdAndEmployeeId(tenantId, employeeId);
    }

    private LeaveRequest requireLeave(String tenantId, String id) {
        return leaves.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("leave request not found"));
    }
}
