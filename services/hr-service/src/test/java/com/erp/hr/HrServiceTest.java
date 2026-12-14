// HrServiceTest: attendance validation, leave decisions and payslip math.
package com.erp.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.hr.model.AttendanceRecord;
import com.erp.hr.model.Employee;
import com.erp.hr.model.LeaveRequest;
import com.erp.hr.model.Payslip;
import com.erp.hr.repository.AttendanceRepository;
import com.erp.hr.repository.EmployeeRepository;
import com.erp.hr.repository.LeaveRepository;
import com.erp.hr.repository.PayslipRepository;
import com.erp.hr.service.HrService;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ConflictException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HrServiceTest {

    private HrService service;
    private Employee employee;
    private PayslipRepository payslipRepo;

    @BeforeEach
    void setUp() {
        EmployeeRepository employees = org.mockito.Mockito.mock(EmployeeRepository.class);
        AttendanceRepository attendance = org.mockito.Mockito.mock(AttendanceRepository.class);
        LeaveRepository leaves = org.mockito.Mockito.mock(LeaveRepository.class);
        payslipRepo = org.mockito.Mockito.mock(PayslipRepository.class);
        employee = new Employee("tenant-1", "علی رضایی", "1234567890", "0912",
                LocalDate.of(2024, 3, 21), new BigDecimal("15000000"));
        org.mockito.Mockito.when(employees.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.of(employee));
        Map<String, LeaveRequest> leaveStore = new HashMap<>();
        org.mockito.Mockito.when(leaves.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            LeaveRequest leave = inv.getArgument(0);
            leaveStore.put(leave.getId(), leave);
            return leave;
        });
        org.mockito.Mockito.when(leaves.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(leaveStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(payslipRepo.save(org.mockito.Mockito.any()))
                .thenAnswer(inv -> inv.getArgument(0));
        org.mockito.Mockito.when(payslipRepo.findByTenantIdAndEmployeeIdAndYearAndMonth(
                        org.mockito.Mockito.eq("tenant-1"), org.mockito.Mockito.anyString(),
                        org.mockito.Mockito.anyInt(), org.mockito.Mockito.anyInt()))
                .thenReturn(Optional.empty());
        service = new HrService(employees, attendance, leaves, payslipRepo);
    }

    @Test
    void attendanceRejectsCheckoutBeforeCheckin() {
        assertThatThrownBy(() -> service.recordAttendance("tenant-1", employee.getId(),
                LocalDate.of(2025, 4, 1), LocalTime.of(9, 0), LocalTime.of(8, 0)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void leaveApprovalGuardsDoubleDecision() {
        LeaveRequest leave = service.requestLeave("tenant-1", employee.getId(),
                LocalDate.of(2025, 4, 10), LocalDate.of(2025, 4, 12), "PAID");
        assertThat(service.approveLeave("tenant-1", leave.getId()).getStatus()).isEqualTo("APPROVED");
        assertThatThrownBy(() -> service.approveLeave("tenant-1", leave.getId()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void leaveRejectPath() {
        LeaveRequest leave = service.requestLeave("tenant-1", employee.getId(),
                LocalDate.of(2025, 5, 1), LocalDate.of(2025, 5, 2), "UNPAID");
        assertThat(service.rejectLeave("tenant-1", leave.getId()).getStatus()).isEqualTo("REJECTED");
    }

    @Test
    void payslipNetPayComputesCorrectly() {
        Payslip payslip = service.generatePayslip("tenant-1", employee.getId(), 2025, 4,
                new BigDecimal("2000000"), new BigDecimal("1000000"));
        assertThat(payslip.getNetPay()).isEqualByComparingTo("16000000");
    }

    @Test
    void duplicatePayslipForSameMonthIsRejected() {
        service.generatePayslip("tenant-1", employee.getId(), 2025, 4, BigDecimal.ZERO, BigDecimal.ZERO);
        org.mockito.Mockito.when(payslipRepo.findByTenantIdAndEmployeeIdAndYearAndMonth(
                        org.mockito.Mockito.eq("tenant-1"), org.mockito.Mockito.eq(employee.getId()),
                        org.mockito.Mockito.eq(2025), org.mockito.Mockito.eq(4)))
                .thenReturn(Optional.of(new Payslip("tenant-1", employee.getId(), 2025, 4,
                        employee.getBaseSalary(), BigDecimal.ZERO, BigDecimal.ZERO)));
        assertThatThrownBy(() -> service.generatePayslip("tenant-1", employee.getId(), 2025, 4,
                BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(ConflictException.class);
    }
}
