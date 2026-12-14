// AttendanceRepository: persistence for attendance records.
package com.erp.hr.repository;

import com.erp.hr.model.AttendanceRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, String> {

    List<AttendanceRecord> findByTenantIdAndEmployeeIdOrderByDateDesc(String tenantId, String employeeId);

    Optional<AttendanceRecord> findByTenantIdAndId(String tenantId, String id);
}
