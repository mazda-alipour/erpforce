// TenantRepository: persistence for tenants.
package com.erp.auth.repository;

import com.erp.auth.model.Tenant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, String> {

    Optional<Tenant> findByName(String name);
}
