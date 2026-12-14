// SalesInvoiceRepository: persistence with numbering support.
package com.erp.trade.repository;

import com.erp.trade.model.SalesInvoice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesInvoiceRepository extends JpaRepository<SalesInvoice, String> {

    Optional<SalesInvoice> findFirstByTenantIdOrderByNumberDesc(String tenantId);

    List<SalesInvoice> findByTenantIdOrderByDateDesc(String tenantId);

    Optional<SalesInvoice> findByTenantIdAndId(String tenantId, String id);
}
