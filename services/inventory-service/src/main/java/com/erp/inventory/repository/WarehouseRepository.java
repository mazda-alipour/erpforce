// WarehouseRepository: persistence for warehouses.
package com.erp.inventory.repository;

import com.erp.inventory.model.Warehouse;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseRepository extends JpaRepository<Warehouse, String> {

    Optional<Warehouse> findByTenantIdAndId(String tenantId, String id);

    List<Warehouse> findByTenantId(String tenantId);
}
