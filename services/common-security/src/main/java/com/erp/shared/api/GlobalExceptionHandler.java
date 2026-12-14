// GlobalExceptionHandler: converts exceptions of every service into the shared ErrorResponse shape.
package com.erp.shared.api;

import com.erp.shared.exception.ApiException;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException exc) {
        return ResponseEntity.status(exc.getStatus())
                .body(ErrorResponse.of(MDC.get("requestId"), exc.getCode(), exc.getMessage(), List.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException exc) {
        List<String> details = exc.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .toList();
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(MDC.get("requestId"), "VALIDATION_FAILED", "request validation failed", details));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException exc) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(MDC.get("requestId"), "MALFORMED_BODY", "request body is not readable", List.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception exc) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(MDC.get("requestId"), "INTERNAL", "unexpected server error", List.of()));
    }
}
