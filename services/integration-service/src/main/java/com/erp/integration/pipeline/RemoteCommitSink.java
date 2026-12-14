// RemoteCommitSink: pushes one canonical row to the owning service over REST.
package com.erp.integration.pipeline;

import com.erp.integration.canonical.EntityType;
import java.util.Map;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;

public class RemoteCommitSink implements CommitSink {

    private final EntityType entityType;
    private final RestTemplate restTemplate;
    private final String targetUrl;
    private final String internalToken;
    private final java.util.function.Function<Map<String, Object>, Map<String, Object>> payloadMapper;

    public RemoteCommitSink(EntityType entityType, RestTemplate restTemplate, String targetUrl,
                            String internalToken,
                            java.util.function.Function<Map<String, Object>, Map<String, Object>> payloadMapper) {
        this.entityType = entityType;
        this.restTemplate = restTemplate;
        this.targetUrl = targetUrl;
        this.internalToken = internalToken;
        this.payloadMapper = payloadMapper;
    }

    @Override
    public EntityType entityType() {
        return entityType;
    }

    @Override
    public CommitOutcome commitRow(String tenantId, Map<String, Object> canonical, String bearerToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String token = bearerToken != null && !bearerToken.isBlank() ? bearerToken : internalToken;
            if (token != null && !token.isBlank()) {
                headers.set("Authorization", token.startsWith("Bearer ") ? token : "Bearer " + token);
            }
            headers.set("X-Tenant-Id", tenantId);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payloadMapper.apply(canonical), headers);
            Map<String, Object> response = restTemplate.postForObject(targetUrl, entity, Map.class);
            return CommitOutcome.ok(response == null ? null : String.valueOf(response.get("id")));
        } catch (Exception exc) {
            return CommitOutcome.failed(exc.getMessage());
        }
    }
}
