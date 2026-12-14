// ChequeRepository: persistence for cheques.
package com.erp.accounting.repository;

import com.erp.accounting.model.Cheque;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChequeRepository extends JpaRepository<Cheque, String> {

    List<Cheque> findByTenantIdAndStatus(String tenantId, String status);

    Optional<Cheque> findByTenantIdAndId(String tenantId, String id);
}
