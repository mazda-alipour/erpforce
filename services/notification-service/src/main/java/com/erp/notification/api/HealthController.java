// HealthController: liveness endpoint consumed by the core service registry.
package com.erp.notification.api;

import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final String serviceName;

    public HealthController(@Value("${spring.application.name:notification-service}") String serviceName) {
        this.serviceName = serviceName;
    }

    @GetMapping("/api/v1/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", serviceName, "checked_at", Instant.now().toString());
    }
}
