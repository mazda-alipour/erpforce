// ZarinpalGateway: implementation of the documented zarinpal.com payment API (v4).
package com.erp.billing.gateway;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ZarinpalGateway implements PaymentGateway {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String merchantId;

    public ZarinpalGateway(RestTemplate restTemplate,
                           @Value("${erp.billing.zarinpal-base-url:https://api.zarinpal.com}") String baseUrl,
                           @Value("${erp.billing.zarinpal-merchant-id:}") String merchantId) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.merchantId = merchantId;
    }

    @Override
    public String name() {
        return "zarinpal";
    }

    @Override
    @SuppressWarnings("unchecked")
    public Initiation initiate(BigDecimal amount, String callbackUrl, String description) {
        if (merchantId == null || merchantId.isBlank()) {
            return new Initiation(false, null, null, "gateway not configured (merchant id missing)");
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> body = Map.of(
                    "merchant_id", merchantId,
                    "amount", amount.longValue(),
                    "callback_url", callbackUrl,
                    "description", description == null ? "ERP subscription" : description);
            Map<String, Object> response = restTemplate.postForObject(
                    baseUrl + "/pg/v4/payment/request.json", new HttpEntity<>(body, headers), Map.class);
            Map<String, Object> data = response == null ? Map.of() : (Map<String, Object>) response.get("data");
            if (data == null || data.get("authority") == null) {
                return new Initiation(false, null, null, "gateway refused the request");
            }
            String authority = String.valueOf(data.get("authority"));
            return new Initiation(true, authority,
                    baseUrl.replace("api.", "www.") + "/pg/StartPay/" + authority, null);
        } catch (Exception exc) {
            return new Initiation(false, null, null, exc.getMessage());
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Verification verify(String paymentRef, BigDecimal amount) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> body = Map.of(
                    "merchant_id", merchantId,
                    "amount", amount.longValue(),
                    "authority", paymentRef);
            Map<String, Object> response = restTemplate.postForObject(
                    baseUrl + "/pg/v4/payment/verify.json", new HttpEntity<>(body, headers), Map.class);
            Map<String, Object> data = response == null ? Map.of() : (Map<String, Object>) response.get("data");
            String code = data == null ? null : String.valueOf(data.get("code"));
            return new Verification("100".equals(code) || "101".equals(code), paymentRef,
                    "100".equals(code) || "101".equals(code) ? null : "verification code " + code);
        } catch (Exception exc) {
            return new Verification(false, paymentRef, exc.getMessage());
        }
    }
}
