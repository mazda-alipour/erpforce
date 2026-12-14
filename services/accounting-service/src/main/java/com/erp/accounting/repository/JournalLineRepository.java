// JournalLineRepository: persistence for journal lines plus report aggregations.
package com.erp.accounting.repository;

import com.erp.accounting.model.JournalLine;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalLineRepository extends JpaRepository<JournalLine, String> {

    List<JournalLine> findByEntryId(String entryId);

    List<JournalLine> findByAccountId(String accountId);

    List<JournalLine> findByAccountIdAndPartyName(String accountId, String partyName);
}
