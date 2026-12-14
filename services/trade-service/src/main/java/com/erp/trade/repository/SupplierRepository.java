// SupplierRepository: persistence for suppliers.
package com.erp.trade.repository;

import com.erp.trade.model.Supplier;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, String> {

    Optional<Supplier> findByTenantIdAndId(String tenantId, String id);

    List<Supplier> findByTenantId(String tenantId);
}
