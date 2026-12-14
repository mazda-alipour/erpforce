// AccountRepository: persistence and lookups for the chart of accounts.
package com.erp.accounting.repository;

import com.erp.accounting.model.Account;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, String> {

    Optional<Account> findByTenantIdAndFiscalYearIdAndCode(String tenantId, String fiscalYearId, String code);

    List<Account> findByTenantIdAndFiscalYearIdOrderByCode(String tenantId, String fiscalYearId);

    Optional<Account> findByTenantIdAndId(String tenantId, String id);
}
