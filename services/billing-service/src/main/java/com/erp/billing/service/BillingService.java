// BillingService: plans, subscriptions, invoices and gateway-mediated payments.
package com.erp.billing.service;

import com.erp.billing.gateway.PaymentGateway;
import com.erp.billing.model.Plan;
import com.erp.billing.model.PlatformInvoice;
import com.erp.billing.model.Subscription;
import com.erp.billing.repository.PlanRepository;
import com.erp.billing.repository.PlatformInvoiceRepository;
import com.erp.billing.repository.SubscriptionRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ConflictException;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BillingService {

    private final PlanRepository plans;
    private final SubscriptionRepository subscriptions;
    private final PlatformInvoiceRepository invoices;
    private final PaymentGateway gateway;

    public BillingService(PlanRepository plans, SubscriptionRepository subscriptions,
                          PlatformInvoiceRepository invoices, PaymentGateway gateway) {
        this.plans = plans;
        this.subscriptions = subscriptions;
        this.invoices = invoices;
        this.gateway = gateway;
    }

    public Plan createPlan(String code, String name, BigDecimal monthlyPrice, List<String> features) {
        plans.findByCode(code).ifPresent(existing -> {
            throw new ConflictException("plan code already exists");
        });
        return plans.save(new Plan(code, name, monthlyPrice, java.util.Set.copyOf(features)));
    }

    public List<Plan> plans() {
        return plans.findAll();
    }

    public Subscription subscribe(String tenantId, String planCode) {
        Plan plan = plans.findByCode(planCode)
                .orElseThrow(() -> new NotFoundException("plan " + planCode + " not found"));
        subscriptions.findByTenantId(tenantId).ifPresent(existing -> {
            if ("ACTIVE".equals(existing.getStatus())) {
                throw new ConflictException("tenant already has an active subscription");
            }
        });
        return subscriptions.save(new Subscription(tenantId, plan.getCode(),
                Instant.now().plus(30, ChronoUnit.DAYS)));
    }

    public Subscription cancel(String tenantId) {
        Subscription subscription = requireSubscription(tenantId);
        subscription.cancel();
        return subscriptions.save(subscription);
    }

    public Subscription subscriptionOf(String tenantId) {
        return requireSubscription(tenantId);
    }

    public PlatformInvoice issueInvoice(String tenantId) {
        Subscription subscription = requireSubscription(tenantId);
        Plan plan = plans.findByCode(subscription.getPlanCode())
                .orElseThrow(() -> new NotFoundException("plan not found"));
        return invoices.save(new PlatformInvoice(tenantId, subscription.getId(), plan.getMonthlyPrice()));
    }

    public List<PlatformInvoice> invoicesOf(String tenantId) {
        return invoices.findByTenantIdOrderByIssuedAtDesc(tenantId);
    }

    public PaymentGateway.Initiation pay(String tenantId, String invoiceId, String callbackUrl) {
        PlatformInvoice invoice = invoices.findByTenantIdAndId(tenantId, invoiceId)
                .orElseThrow(() -> new NotFoundException("invoice not found"));
        if ("PAID".equals(invoice.getStatus())) {
            throw new BadRequestException("invoice already paid");
        }
        PaymentGateway.Initiation initiation = gateway.initiate(invoice.getAmount(), callbackUrl,
                "invoice " + invoice.getId());
        if (initiation.ok()) {
            invoice.setPaymentRef(initiation.paymentRef());
            invoices.save(invoice);
        }
        return initiation;
    }

    public PlatformInvoice confirmPayment(String paymentRef) {
        PlatformInvoice invoice = invoices.findByPaymentRef(paymentRef)
                .orElseThrow(() -> new NotFoundException("no invoice for payment reference"));
        PaymentGateway.Verification verification = gateway.verify(paymentRef, invoice.getAmount());
        if (!verification.success()) {
            throw new BadRequestException("payment verification failed: " + verification.error());
        }
        invoice.markPaid(paymentRef);
        return invoices.save(invoice);
    }

    public void ensureDefaultPlans() {
        if (plans.findByCode("basic").isEmpty()) {
            plans.save(new Plan("basic", "پایه", new BigDecimal("490000"),
                    java.util.Set.of("accounting", "inventory", "trade")));
        }
        if (plans.findByCode("pro").isEmpty()) {
            plans.save(new Plan("pro", "حرفه‌ای", new BigDecimal("1490000"), java.util.Set.of("*")));
        }
    }

    private Subscription requireSubscription(String tenantId) {
        return subscriptions.findByTenantId(tenantId)
                .orElseThrow(() -> new NotFoundException("no subscription for tenant"));
    }
}
