// InvoiceRepository: persistence for sales and purchase invoices.
package com.erp.accounting.repository;

import com.erp.accounting.model.Invoice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, String> {

    Optional<Invoice> findFirstByTenantIdAndInvoiceTypeOrderByNumberDesc(String tenantId, String invoiceType);

    List<Invoice> findByTenantIdOrderByDateDesc(String tenantId);

    Optional<Invoice> findByTenantIdAndId(String tenantId, String id);
}
