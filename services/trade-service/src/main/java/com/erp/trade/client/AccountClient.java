// AccountClient: calls accounting-service to post invoice journals for confirmed trade documents.
package com.erp.trade.client;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class AccountClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String bearerToken;

    public AccountClient(RestTemplate restTemplate,
                         @Value("${erp.accounting-service-url:http://localhost:8104}") String baseUrl,
                         @Value("${erp.internal-bearer-token:}") String bearerToken) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.bearerToken = bearerToken;
    }

    public String createSalesInvoice(String fiscalYearId, String partyName, LocalDate date,
                                     BigDecimal subtotal, BigDecimal tax) {
        Map<String, Object> body = Map.of(
                "fiscalYearId", fiscalYearId,
                "invoiceType", "SALES",
                "partyName", partyName,
                "date", date.toString(),
                "subtotal", subtotal,
                "tax", tax);
        return post("/api/v1/accounting/invoices", body);
    }

    public String createPurchaseInvoice(String fiscalYearId, String partyName, LocalDate date,
                                        BigDecimal subtotal, BigDecimal tax) {
        Map<String, Object> body = Map.of(
                "fiscalYearId", fiscalYearId,
                "invoiceType", "PURCHASE",
                "partyName", partyName,
                "date", date.toString(),
                "subtotal", subtotal,
                "tax", tax);
        return post("/api/v1/accounting/invoices", body);
    }

    private String post(String path, Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (bearerToken != null && !bearerToken.isBlank()) {
            headers.set("Authorization", "Bearer " + bearerToken);
        }
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        Map<String, Object> response = restTemplate.postForObject(baseUrl + path, entity, Map.class);
        return response == null ? null : String.valueOf(response.get("id"));
    }
}
