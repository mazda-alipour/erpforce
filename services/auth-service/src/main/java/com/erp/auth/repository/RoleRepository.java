// RoleRepository: persistence for tenant roles.
package com.erp.auth.repository;

import com.erp.auth.model.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, String> {

    Optional<Role> findByTenantIdAndName(String tenantId, String name);

    List<Role> findByTenantId(String tenantId);
}
