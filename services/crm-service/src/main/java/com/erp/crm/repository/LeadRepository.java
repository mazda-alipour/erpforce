// LeadRepository: persistence for leads.
package com.erp.crm.repository;

import com.erp.crm.model.Lead;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeadRepository extends JpaRepository<Lead, String> {

    List<Lead> findByTenantId(String tenantId);

    Optional<Lead> findByTenantIdAndId(String tenantId, String id);
}
