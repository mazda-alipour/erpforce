// OpportunityRepository: persistence for opportunities.
package com.erp.crm.repository;

import com.erp.crm.model.Opportunity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OpportunityRepository extends JpaRepository<Opportunity, String> {

    List<Opportunity> findByTenantId(String tenantId);

    Optional<Opportunity> findByTenantIdAndId(String tenantId, String id);
}
