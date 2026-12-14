// JournalEntryRepository: persistence for journal entries with numbering support.
package com.erp.accounting.repository;

import com.erp.accounting.model.JournalEntry;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, String> {

    Optional<JournalEntry> findFirstByTenantIdAndFiscalYearIdOrderByNumberDesc(String tenantId, String fiscalYearId);

    List<JournalEntry> findByTenantIdAndFiscalYearIdOrderByDateAscNumberAsc(String tenantId, String fiscalYearId);
}
