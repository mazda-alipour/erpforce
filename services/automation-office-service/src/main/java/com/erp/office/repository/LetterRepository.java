// LetterRepository: persistence for letters with numbering.
package com.erp.office.repository;

import com.erp.office.model.Letter;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LetterRepository extends JpaRepository<Letter, String> {

    Optional<Letter> findFirstByTenantIdOrderByNumberDesc(String tenantId);

    List<Letter> findByTenantIdOrderByDateDesc(String tenantId);

    Optional<Letter> findByTenantIdAndId(String tenantId, String id);
}
