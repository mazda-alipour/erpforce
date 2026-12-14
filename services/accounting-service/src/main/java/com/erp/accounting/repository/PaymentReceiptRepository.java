// PaymentReceiptRepository: persistence for receipts and payments.
package com.erp.accounting.repository;

import com.erp.accounting.model.PaymentReceipt;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentReceiptRepository extends JpaRepository<PaymentReceipt, String> {

    Optional<PaymentReceipt> findFirstByTenantIdAndTypeOrderByNumberDesc(String tenantId, String type);
}
