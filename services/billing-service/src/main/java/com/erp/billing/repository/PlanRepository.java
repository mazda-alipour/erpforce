// PlanRepository: persistence for plans.
package com.erp.billing.repository;

import com.erp.billing.model.Plan;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<Plan, String> {

    Optional<Plan> findByCode(String code);
}
