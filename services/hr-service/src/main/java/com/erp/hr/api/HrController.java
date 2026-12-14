// HrController: REST surface for the HR module.
package com.erp.hr.api;

import com.erp.hr.model.AttendanceRecord;
import com.erp.hr.model.Employee;
import com.erp.hr.model.LeaveRequest;
import com.erp.hr.model.Payslip;
import com.erp.hr.service.HrService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hr")
public class HrController {

    private final HrService hr;

    public HrController(HrService hr) {
        this.hr = hr;
    }

    public record HireRequest(String fullName, String nationalId, String phone, LocalDate hireDate,
                              BigDecimal baseSalary) {
    }

    public record AttendanceRequest(String employeeId, LocalDate date, LocalTime checkIn, LocalTime checkOut) {
    }

    public record LeaveRequestDto(String employeeId, LocalDate from, LocalDate to, String type) {
    }

    public record PayslipRequest(String employeeId, int year, int month, BigDecimal overtime, BigDecimal deductions) {
    }

    public record EmployeeView(String id, String fullName, String status, BigDecimal baseSalary) {
        static EmployeeView of(Employee employee) {
            return new EmployeeView(employee.getId(), employee.getFullName(), employee.getStatus(),
                    employee.getBaseSalary());
        }
    }

    public record LeaveView(String id, String employeeId, LocalDate from, LocalDate to, String status) {
        static LeaveView of(LeaveRequest leave) {
            return new LeaveView(leave.getId(), leave.getEmployeeId(), leave.getFrom(), leave.getTo(),
                    leave.getStatus());
        }
    }

    public record PayslipView(String id, String employeeId, int year, int month, BigDecimal netPay) {
        static PayslipView of(Payslip payslip) {
            return new PayslipView(payslip.getId(), payslip.getEmployeeId(), payslip.getYear(),
                    payslip.getMonth(), payslip.getNetPay());
        }
    }

    @PostMapping("/employees")
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeView hire(@RequestBody HireRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return EmployeeView.of(hr.hire(context.tenantId(), request.fullName(), request.nationalId(),
                request.phone(), request.hireDate(), request.baseSalary()));
    }

    @GetMapping("/employees")
    public List<EmployeeView> list() {
        AuthContext context = AuthContext.current().orElseThrow();
        return hr.list(context.tenantId()).stream().map(EmployeeView::of).toList();
    }

    @PostMapping("/employees/{id}/terminate")
    public EmployeeView terminate(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return EmployeeView.of(hr.terminate(context.tenantId(), id));
    }

    @PostMapping("/attendance")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> attendance(@RequestBody AttendanceRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        AttendanceRecord record = hr.recordAttendance(context.tenantId(), request.employeeId(),
                request.date(), request.checkIn(), request.checkOut());
        return Map.of("id", record.getId(), "workedMinutes",
                String.valueOf(record.worked().toMinutes()));
    }

    @PostMapping("/leaves")
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveView requestLeave(@RequestBody LeaveRequestDto request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return LeaveView.of(hr.requestLeave(context.tenantId(), request.employeeId(), request.from(),
                request.to(), request.type()));
    }

    @PostMapping("/leaves/{id}/approve")
    public LeaveView approve(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return LeaveView.of(hr.approveLeave(context.tenantId(), id));
    }

    @PostMapping("/leaves/{id}/reject")
    public LeaveView reject(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return LeaveView.of(hr.rejectLeave(context.tenantId(), id));
    }

    @PostMapping("/payslips")
    @ResponseStatus(HttpStatus.CREATED)
    public PayslipView payslip(@RequestBody PayslipRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return PayslipView.of(hr.generatePayslip(context.tenantId(), request.employeeId(), request.year(),
                request.month(), request.overtime(), request.deductions()));
    }

    @GetMapping("/payslips/{employeeId}")
    public List<PayslipView> payslips(@PathVariable String employeeId) {
        AuthContext context = AuthContext.current().orElseThrow();
        return hr.payslipsOf(context.tenantId(), employeeId).stream().map(PayslipView::of).toList();
    }
}
