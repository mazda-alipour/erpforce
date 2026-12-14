// PlatformInvoice: one billing cycle charge with its payment reference.
package com.erp.billing.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "platform_invoices")
public class PlatformInvoice {

    @Id
    private String id;

    private String tenantId;

    private String subscriptionId;

    private BigDecimal amount;

    private String status;

    private String paymentRef;

    private Instant issuedAt;

    protected PlatformInvoice() {
    }

    public PlatformInvoice(String tenantId, String subscriptionId, BigDecimal amount) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.subscriptionId = subscriptionId;
        this.amount = amount;
        this.status = "PENDING";
        this.issuedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getStatus() {
        return status;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public void markPaid(String paymentRef) {
        this.status = "PAID";
        this.paymentRef = paymentRef;
    }

    public void setPaymentRef(String paymentRef) {
        this.paymentRef = paymentRef;
    }
}
