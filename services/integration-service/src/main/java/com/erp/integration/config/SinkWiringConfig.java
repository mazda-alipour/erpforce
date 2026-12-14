// SinkWiringConfig: registers remote sinks for the entity types whose services are live.
package com.erp.integration.config;

import com.erp.integration.canonical.EntityType;
import com.erp.integration.pipeline.RemoteCommitSink;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class SinkWiringConfig {

    @Bean
    public RestTemplate integrationRestTemplate() {
        return new RestTemplate();
    }

    @Bean
    public List<com.erp.integration.pipeline.CommitSink> commitSinks(
            RestTemplate restTemplate,
            @Value("${erp.trade-service-url:http://localhost:8106}") String tradeUrl,
            @Value("${erp.inventory-service-url:http://localhost:8105}") String inventoryUrl,
            @Value("${erp.internal-bearer-token:}") String internalToken) {
        Function<Map<String, Object>, Map<String, Object>> partyPayload = canonical -> Map.of(
                "name", String.valueOf(canonical.getOrDefault("name", "")),
                "phone", String.valueOf(canonical.getOrDefault("phone", "")),
                "email", String.valueOf(canonical.getOrDefault("email", "")),
                "nationalId", String.valueOf(canonical.getOrDefault("national_id", "")),
                "address", String.valueOf(canonical.getOrDefault("address", "")));
        Function<Map<String, Object>, Map<String, Object>> productPayload = canonical -> Map.of(
                "sku", String.valueOf(canonical.getOrDefault("sku", "")),
                "name", String.valueOf(canonical.getOrDefault("name", "")),
                "barcode", String.valueOf(canonical.getOrDefault("barcode", "")),
                "unit", String.valueOf(canonical.getOrDefault("unit", "")),
                "salePrice", canonical.getOrDefault("sale_price", 0));
        return List.of(
                new RemoteCommitSink(EntityType.CUSTOMER, restTemplate,
                        tradeUrl + "/api/v1/customers/import-row", internalToken, partyPayload),
                new RemoteCommitSink(EntityType.SUPPLIER, restTemplate,
                        tradeUrl + "/api/v1/suppliers/import-row", internalToken, partyPayload),
                new RemoteCommitSink(EntityType.PRODUCT, restTemplate,
                        inventoryUrl + "/api/v1/products/import-row", internalToken, productPayload)
        );
    }
}
