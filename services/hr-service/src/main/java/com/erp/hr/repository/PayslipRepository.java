// PayslipRepository: persistence for payslips.
package com.erp.hr.repository;

import com.erp.hr.model.Payslip;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayslipRepository extends JpaRepository<Payslip, String> {

    List<Payslip> findByTenantIdAndEmployeeId(String tenantId, String employeeId);

    Optional<Payslip> findByTenantIdAndEmployeeIdAndYearAndMonth(String tenantId, String employeeId,
                                                                 int year, int month);
}
