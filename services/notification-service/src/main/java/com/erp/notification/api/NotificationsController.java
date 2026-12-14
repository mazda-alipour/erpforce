// NotificationsController: outbound SMS/email sending and tenant delivery history.
package com.erp.notification.api;

import com.erp.notification.dto.SendNotificationRequest;
import com.erp.notification.model.Notification;
import com.erp.notification.service.NotificationService;
import com.erp.shared.security.AuthContext;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationsController {

    private final NotificationService notifications;

    public NotificationsController(NotificationService notifications) {
        this.notifications = notifications;
    }

    public record NotificationView(String id, String channel, String recipient, String subject,
                                   String status, String error, String createdAt) {
        static NotificationView of(Notification notification) {
            return new NotificationView(notification.getId(), notification.getChannel(), notification.getRecipient(),
                    notification.getSubject(), notification.getStatus(), notification.getError(),
                    notification.getCreatedAt().toString());
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationView send(@Valid @RequestBody SendNotificationRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return NotificationView.of(notifications.send(context.tenantId(), request.channel(),
                request.recipient(), request.subject(), request.body()));
    }

    @GetMapping
    public List<NotificationView> history() {
        AuthContext context = AuthContext.current().orElseThrow();
        return notifications.history(context.tenantId()).stream().map(NotificationView::of).toList();
    }
}
