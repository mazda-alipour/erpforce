// RateLimitException: caller exceeded an allowed request rate.
package com.erp.shared.exception;

import org.springframework.http.HttpStatus;

public class RateLimitException extends ApiException {
    public RateLimitException(String message) {
        super("RATE_LIMITED", HttpStatus.TOO_MANY_REQUESTS, message);
    }
}
