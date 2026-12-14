// ErrorResponse: single standard error payload returned by every ERP service.
package com.erp.shared.api;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        Instant timestamp,
        String requestId,
        String code,
        String message,
        List<String> details
) {
    public static ErrorResponse of(String requestId, String code, String message, List<String> details) {
        return new ErrorResponse(Instant.now(), requestId, code, message, details == null ? List.of() : details);
    }
}
