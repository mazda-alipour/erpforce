// WorkflowDefinitionRepository: persistence for workflow definitions.
package com.erp.office.repository;

import com.erp.office.model.WorkflowDefinition;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, String> {

    List<WorkflowDefinition> findByTenantId(String tenantId);

    Optional<WorkflowDefinition> findByTenantIdAndId(String tenantId, String id);
}
