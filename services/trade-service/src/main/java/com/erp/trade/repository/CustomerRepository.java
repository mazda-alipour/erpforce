// CustomerRepository: persistence for customers.
package com.erp.trade.repository;

import com.erp.trade.model.Customer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, String> {

    Optional<Customer> findByTenantIdAndId(String tenantId, String id);

    List<Customer> findByTenantId(String tenantId);
}
