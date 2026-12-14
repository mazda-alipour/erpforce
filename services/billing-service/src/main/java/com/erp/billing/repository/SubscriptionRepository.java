// SubscriptionRepository: persistence for subscriptions.
package com.erp.billing.repository;

import com.erp.billing.model.Subscription;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionRepository extends JpaRepository<Subscription, String> {

    Optional<Subscription> findByTenantId(String tenantId);

    List<Subscription> findByStatus(String status);
}
