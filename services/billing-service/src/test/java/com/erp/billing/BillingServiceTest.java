// BillingServiceTest: subscription lifecycle and gateway-mediated payment flow.
package com.erp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.billing.gateway.PaymentGateway;
import com.erp.billing.model.Plan;
import com.erp.billing.model.PlatformInvoice;
import com.erp.billing.model.Subscription;
import com.erp.billing.repository.PlanRepository;
import com.erp.billing.repository.PlatformInvoiceRepository;
import com.erp.billing.repository.SubscriptionRepository;
import com.erp.billing.service.BillingService;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ConflictException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BillingServiceTest {

    private BillingService service;
    private Map<String, Subscription> subscriptionStore;
    private Map<String, PlatformInvoice> invoiceStore;
    private FakeGateway gateway;

    static class FakeGateway implements PaymentGateway {
        String nextRef = "auth-1";
        boolean verifySuccess = true;

        @Override
        public String name() {
            return "fake";
        }

        @Override
        public Initiation initiate(BigDecimal amount, String callbackUrl, String description) {
            return new Initiation(true, nextRef, "https://pay/start/" + nextRef, null);
        }

        @Override
        public Verification verify(String paymentRef, BigDecimal amount) {
            return new Verification(verifySuccess, paymentRef, verifySuccess ? null : "bad");
        }
    }

    @BeforeEach
    void setUp() {
        PlanRepository plans = org.mockito.Mockito.mock(PlanRepository.class);
        SubscriptionRepository subscriptions = org.mockito.Mockito.mock(SubscriptionRepository.class);
        PlatformInvoiceRepository invoices = org.mockito.Mockito.mock(PlatformInvoiceRepository.class);
        subscriptionStore = new HashMap<>();
        invoiceStore = new HashMap<>();
        org.mockito.Mockito.when(plans.save(org.mockito.Mockito.any()))
                .thenAnswer(inv -> inv.getArgument(0));
        org.mockito.Mockito.when(plans.findByCode("basic"))
                .thenAnswer(inv -> Optional.of(new Plan("basic", "basic", new BigDecimal("490000"), java.util.Set.of("x"))));
        org.mockito.Mockito.when(subscriptions.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            Subscription subscription = inv.getArgument(0);
            subscriptionStore.put(subscription.getId(), subscription);
            return subscription;
        });
        org.mockito.Mockito.when(subscriptions.findByTenantId("tenant-1"))
                .thenAnswer(inv -> subscriptionStore.values().stream()
                        .filter(s -> s.getTenantId().equals("tenant-1")).findFirst());
        org.mockito.Mockito.when(invoices.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            PlatformInvoice invoice = inv.getArgument(0);
            invoiceStore.put(invoice.getId(), invoice);
            return invoice;
        });
        org.mockito.Mockito.when(invoices.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(invoiceStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(invoices.findByPaymentRef(org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> invoiceStore.values().stream()
                        .filter(i -> inv.getArgument(0).equals(i.getPaymentRef())).findFirst());
        gateway = new FakeGateway();
        service = new BillingService(plans, subscriptions, invoices, gateway);
        service.ensureDefaultPlans();
    }

    @Test
    void subscribeCreatesActiveSubscription() {
        Subscription subscription = service.subscribe("tenant-1", "basic");
        assertThat(subscription.getStatus()).isEqualTo("ACTIVE");
        assertThat(subscription.getPlanCode()).isEqualTo("basic");
        assertThatThrownBy(() -> service.subscribe("tenant-1", "basic"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void cancelThenResubscribeIsAllowed() {
        Subscription subscription = service.subscribe("tenant-1", "basic");
        service.cancel("tenant-1");
        assertThat(subscription.getStatus()).isEqualTo("CANCELLED");
        Subscription again = service.subscribe("tenant-1", "basic");
        assertThat(again.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void invoiceIssuedFromPlanPrice() {
        service.subscribe("tenant-1", "basic");
        PlatformInvoice invoice = service.issueInvoice("tenant-1");
        assertThat(invoice.getAmount()).isEqualByComparingTo("490000");
        assertThat(invoice.getStatus()).isEqualTo("PENDING");
    }

    @Test
    void payFlowInitiatesAndCallbackConfirms() {
        service.subscribe("tenant-1", "basic");
        PlatformInvoice invoice = service.issueInvoice("tenant-1");
        PaymentGateway.Initiation initiation = service.pay("tenant-1", invoice.getId(),
                "https://app/callback");
        assertThat(initiation.ok()).isTrue();
        assertThat(invoiceStore.get(invoice.getId()).getPaymentRef()).isEqualTo("auth-1");
        PlatformInvoice paid = service.confirmPayment("auth-1");
        assertThat(paid.getStatus()).isEqualTo("PAID");
        assertThatThrownBy(() -> service.pay("tenant-1", invoice.getId(), "https://app/callback"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void failedVerificationKeepsInvoiceUnpaid() {
        service.subscribe("tenant-1", "basic");
        PlatformInvoice invoice = service.issueInvoice("tenant-1");
        service.pay("tenant-1", invoice.getId(), "https://app/callback");
        gateway.verifySuccess = false;
        assertThatThrownBy(() -> service.confirmPayment("auth-1"))
                .isInstanceOf(BadRequestException.class);
        assertThat(invoiceStore.get(invoice.getId()).getStatus()).isEqualTo("PENDING");
    }
}
