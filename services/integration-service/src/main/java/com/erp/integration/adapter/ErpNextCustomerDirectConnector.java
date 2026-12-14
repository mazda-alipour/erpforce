// ErpNextCustomerDirectConnector: documented Frappe REST API of ERPNext (token auth, /api/resource).
package com.erp.integration.adapter;

import com.erp.shared.exception.BadRequestException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ErpNextCustomerDirectConnector implements DirectConnector {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiKey;
    private final String apiSecret;

    public ErpNextCustomerDirectConnector(RestTemplate restTemplate,
                                          @Value("${erp.erpnext.base-url:}") String baseUrl,
                                          @Value("${erp.erpnext.api-key:}") String apiKey,
                                          @Value("${erp.erpnext.api-secret:}") String apiSecret) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl == null ? "" : baseUrl.replaceAll("/$", "");
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
    }

    @Override
    public String code() {
        return "erpnext-customers";
    }

    @Override
    public List<Map<String, Object>> fetchRows(String bearerToken) {
        if (baseUrl.isBlank() || apiKey.isBlank()) {
            throw new BadRequestException("ERPNext connector is not configured (erp.erpnext.* in .env)");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "token " + apiKey + ":" + apiSecret);
        org.springframework.core.ParameterizedTypeReference<Map<String, Object>> type =
                new org.springframework.core.ParameterizedTypeReference<>() {
                };
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                baseUrl + "/api/resource/Customer?limit_page_length=200",
                HttpMethod.GET, new HttpEntity<>(headers), type);
        List<Map<String, Object>> data = response.getBody() == null
                ? List.of() : (List<Map<String, Object>>) response.getBody().getOrDefault("data", List.of());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> entry : data) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", entry.get("customer_name"));
            row.put("phone", entry.get("mobile_no"));
            row.put("email", entry.get("email_id"));
            row.put("address", entry.get("customer_primary_address"));
            rows.add(row);
        }
        return rows;
    }
}
