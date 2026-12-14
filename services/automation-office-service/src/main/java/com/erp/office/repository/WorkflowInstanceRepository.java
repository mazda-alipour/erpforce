// WorkflowInstanceRepository: persistence for workflow instances.
package com.erp.office.repository;

import com.erp.office.model.WorkflowInstance;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, String> {

    List<WorkflowInstance> findByTenantId(String tenantId);

    Optional<WorkflowInstance> findByTenantIdAndId(String tenantId, String id);
}
