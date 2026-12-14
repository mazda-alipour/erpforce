// SendNotificationRequest: outbound notification request payload.
package com.erp.notification.dto;

import jakarta.validation.constraints.NotBlank;

public record SendNotificationRequest(
        @NotBlank String channel,
        @NotBlank String recipient,
        String subject,
        @NotBlank String body
) {
}
