// BankAccountRepository: persistence for banks and cash drawers.
package com.erp.accounting.repository;

import com.erp.accounting.model.BankAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankAccountRepository extends JpaRepository<BankAccount, String> {

    List<BankAccount> findByTenantId(String tenantId);

    Optional<BankAccount> findByTenantIdAndId(String tenantId, String id);
}
