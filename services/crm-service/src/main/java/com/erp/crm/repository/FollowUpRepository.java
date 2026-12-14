// FollowUpRepository: persistence for follow-ups.
package com.erp.crm.repository;

import com.erp.crm.model.FollowUp;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FollowUpRepository extends JpaRepository<FollowUp, String> {

    List<FollowUp> findByTenantIdAndDoneFalse(String tenantId);

    Optional<FollowUp> findByTenantIdAndId(String tenantId, String id);
}
