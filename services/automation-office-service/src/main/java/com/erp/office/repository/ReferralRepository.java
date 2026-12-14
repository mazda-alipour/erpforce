// ReferralRepository: persistence for referrals.
package com.erp.office.repository;

import com.erp.office.model.Referral;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReferralRepository extends JpaRepository<Referral, String> {

    List<Referral> findByTenantIdAndToUserIdAndStatus(String tenantId, String toUserId, String status);

    Optional<Referral> findByTenantIdAndId(String tenantId, String id);
}
