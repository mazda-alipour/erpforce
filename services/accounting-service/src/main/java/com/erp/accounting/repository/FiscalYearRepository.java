// FiscalYearRepository: persistence for fiscal years.
package com.erp.accounting.repository;

import com.erp.accounting.model.FiscalYear;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FiscalYearRepository extends JpaRepository<FiscalYear, String> {

    List<FiscalYear> findByTenantIdOrderByStartDateDesc(String tenantId);
}
