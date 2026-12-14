// ProductRepository: persistence and SKU lookup.
package com.erp.inventory.repository;

import com.erp.inventory.model.Product;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, String> {

    Optional<Product> findByTenantIdAndSku(String tenantId, String sku);

    Optional<Product> findByTenantIdAndId(String tenantId, String id);

    List<Product> findByTenantId(String tenantId);
}
