// PurchaseInvoiceRepository: persistence with numbering support.
package com.erp.trade.repository;

import com.erp.trade.model.PurchaseInvoice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseInvoiceRepository extends JpaRepository<PurchaseInvoice, String> {

    Optional<PurchaseInvoice> findFirstByTenantIdOrderByNumberDesc(String tenantId);

    List<PurchaseInvoice> findByTenantIdOrderByDateDesc(String tenantId);

    Optional<PurchaseInvoice> findByTenantIdAndId(String tenantId, String id);
}
