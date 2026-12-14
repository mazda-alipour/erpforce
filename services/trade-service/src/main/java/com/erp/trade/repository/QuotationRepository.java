// QuotationRepository: persistence for quotations.
package com.erp.trade.repository;

import com.erp.trade.model.Quotation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotationRepository extends JpaRepository<Quotation, String> {

    Optional<Quotation> findFirstByTenantIdOrderByNumberDesc(String tenantId);

    List<Quotation> findByTenantIdOrderByDateDesc(String tenantId);

    Optional<Quotation> findByTenantIdAndId(String tenantId, String id);
}
