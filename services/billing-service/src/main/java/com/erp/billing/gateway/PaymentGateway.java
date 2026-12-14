// PaymentGateway: abstraction over Iranian payment providers.
package com.erp.billing.gateway;

import java.math.BigDecimal;

public interface PaymentGateway {

    String name();

    Initiation initiate(BigDecimal amount, String callbackUrl, String description);

    Verification verify(String paymentRef, BigDecimal amount);

    record Initiation(boolean ok, String paymentRef, String redirectUrl, String error) {
    }

    record Verification(boolean success, String paymentRef, String error) {
    }
}
