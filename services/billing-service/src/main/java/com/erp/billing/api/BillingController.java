// BillingController: subscription management and payment endpoints.
package com.erp.billing.api;

import com.erp.billing.gateway.PaymentGateway;
import com.erp.billing.model.Plan;
import com.erp.billing.model.PlatformInvoice;
import com.erp.billing.model.Subscription;
import com.erp.billing.service.BillingService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {

    private final BillingService billing;

    public BillingController(BillingService billing) {
        this.billing = billing;
    }

    public record PlanRequest(String code, String name, BigDecimal monthlyPrice, List<String> features) {
    }

    public record PlanView(String code, String name, BigDecimal monthlyPrice, List<String> features) {
        static PlanView of(Plan plan) {
            return new PlanView(plan.getCode(), plan.getName(), plan.getMonthlyPrice(),
                    List.copyOf(plan.getFeatures()));
        }
    }

    public record SubscriptionView(String id, String planCode, String status, String renewsAt) {
        static SubscriptionView of(Subscription subscription) {
            return new SubscriptionView(subscription.getId(), subscription.getPlanCode(),
                    subscription.getStatus(), subscription.getRenewsAt().toString());
        }
    }

    public record InvoiceView(String id, BigDecimal amount, String status, String paymentRef) {
        static InvoiceView of(PlatformInvoice invoice) {
            return new InvoiceView(invoice.getId(), invoice.getAmount(), invoice.getStatus(),
                    invoice.getPaymentRef());
        }
    }

    public record PayRequest(String invoiceId, String callbackUrl) {
    }

    @PostMapping("/plans")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanView createPlan(@RequestBody PlanRequest request) {
        AuthContext.current().orElseThrow();
        return PlanView.of(billing.createPlan(request.code(), request.name(), request.monthlyPrice(),
                request.features()));
    }

    @GetMapping("/plans")
    public List<PlanView> plans() {
        AuthContext.current().orElseThrow();
        return billing.plans().stream().map(PlanView::of).toList();
    }

    @PostMapping("/subscribe")
    public SubscriptionView subscribe(@RequestBody java.util.Map<String, String> body) {
        AuthContext context = AuthContext.current().orElseThrow();
        return SubscriptionView.of(billing.subscribe(context.tenantId(), body.get("planCode")));
    }

    @PostMapping("/cancel")
    public SubscriptionView cancel() {
        AuthContext context = AuthContext.current().orElseThrow();
        return SubscriptionView.of(billing.cancel(context.tenantId()));
    }

    @GetMapping("/subscription")
    public SubscriptionView subscription() {
        AuthContext context = AuthContext.current().orElseThrow();
        return SubscriptionView.of(billing.subscriptionOf(context.tenantId()));
    }

    @PostMapping("/invoices")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceView issueInvoice() {
        AuthContext context = AuthContext.current().orElseThrow();
        return InvoiceView.of(billing.issueInvoice(context.tenantId()));
    }

    @GetMapping("/invoices")
    public List<InvoiceView> invoices() {
        AuthContext context = AuthContext.current().orElseThrow();
        return billing.invoicesOf(context.tenantId()).stream().map(InvoiceView::of).toList();
    }

    @PostMapping("/pay")
    public PaymentGateway.Initiation pay(@RequestBody PayRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return billing.pay(context.tenantId(), request.invoiceId(), request.callbackUrl());
    }

    @GetMapping("/callback")
    public InvoiceView callback(@RequestParam String paymentRef) {
        return InvoiceView.of(billing.confirmPayment(paymentRef));
    }
}
