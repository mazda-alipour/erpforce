// InventoryClient: calls inventory-service to apply stock effects of confirmed trade documents.
package com.erp.trade.client;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class InventoryClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String bearerToken;

    public InventoryClient(RestTemplate restTemplate,
                           @Value("${erp.inventory-service-url:http://localhost:8105}") String baseUrl,
                           @Value("${erp.internal-bearer-token:}") String bearerToken) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.bearerToken = bearerToken;
    }

    public String stockOut(String productId, String warehouseId, BigDecimal quantity, String referenceId) {
        return move("/api/v1/stock/out", productId, warehouseId, quantity, referenceId);
    }

    public String stockIn(String productId, String warehouseId, BigDecimal quantity, String referenceId) {
        return move("/api/v1/stock/in", productId, warehouseId, quantity, referenceId);
    }

    private String move(String path, String productId, String warehouseId, BigDecimal quantity, String referenceId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (bearerToken != null && !bearerToken.isBlank()) {
            headers.set("Authorization", "Bearer " + bearerToken);
        }
        Map<String, Object> body = Map.of(
                "productId", productId,
                "warehouseId", warehouseId,
                "quantity", quantity,
                "referenceType", "TRADE_INVOICE",
                "referenceId", referenceId);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        Map<String, Object> response = restTemplate.postForObject(baseUrl + path, entity, Map.class);
        return response == null ? null : String.valueOf(response.get("id"));
    }
}
