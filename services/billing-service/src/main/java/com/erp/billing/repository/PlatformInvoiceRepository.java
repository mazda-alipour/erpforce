// PlatformInvoiceRepository: persistence for platform invoices.
package com.erp.billing.repository;

import com.erp.billing.model.PlatformInvoice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformInvoiceRepository extends JpaRepository<PlatformInvoice, String> {

    List<PlatformInvoice> findByTenantIdOrderByIssuedAtDesc(String tenantId);

    Optional<PlatformInvoice> findByTenantIdAndId(String tenantId, String id);

    Optional<PlatformInvoice> findByPaymentRef(String paymentRef);
}
