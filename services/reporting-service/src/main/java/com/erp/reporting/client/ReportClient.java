// ReportClient: reads data from other services on behalf of the caller's token.
package com.erp.reporting.client;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ReportClient {

    private final RestTemplate restTemplate;
    private final String tradeUrl;
    private final String inventoryUrl;
    private final String accountingUrl;

    public ReportClient(RestTemplate restTemplate,
                        @Value("${erp.trade-service-url:http://localhost:8106}") String tradeUrl,
                        @Value("${erp.inventory-service-url:http://localhost:8105}") String inventoryUrl,
                        @Value("${erp.accounting-service-url:http://localhost:8104}") String accountingUrl) {
        this.restTemplate = restTemplate;
        this.tradeUrl = tradeUrl;
        this.inventoryUrl = inventoryUrl;
        this.accountingUrl = accountingUrl;
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> list(String bearerToken, String url) {
        try {
            HttpHeaders headers = new HttpHeaders();
            if (bearerToken != null && !bearerToken.isBlank()) {
                headers.set("Authorization", bearerToken);
            }
            Map<String, Object> body = restTemplate.exchange(url, HttpMethod.GET,
                    new HttpEntity<>(headers), Map.class).getBody();
            if (body == null) {
                return List.of();
            }
            Object content = body.get("content");
            if (content instanceof List) {
                return (List<Map<String, Object>>) content;
            }
            return List.of();
        } catch (Exception exc) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> rawList(String bearerToken, String url) {
        try {
            HttpHeaders headers = new HttpHeaders();
            if (bearerToken != null && !bearerToken.isBlank()) {
                headers.set("Authorization", bearerToken);
            }
            Object body = restTemplate.exchange(url, HttpMethod.GET,
                    new HttpEntity<>(headers), List.class).getBody();
            return body == null ? List.of() : (List<Map<String, Object>>) body;
        } catch (Exception exc) {
            return List.of();
        }
    }

    public String tradeUrl() {
        return tradeUrl;
    }

    public String inventoryUrl() {
        return inventoryUrl;
    }

    public String accountingUrl() {
        return accountingUrl;
    }
}
