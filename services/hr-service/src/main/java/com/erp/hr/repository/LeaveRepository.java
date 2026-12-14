// LeaveRepository: persistence for leave requests.
package com.erp.hr.repository;

import com.erp.hr.model.LeaveRequest;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveRepository extends JpaRepository<LeaveRequest, String> {

    List<LeaveRequest> findByTenantIdAndStatus(String tenantId, String status);

    Optional<LeaveRequest> findByTenantIdAndId(String tenantId, String id);
}
