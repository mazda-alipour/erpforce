// InAppNotificationsController: the current user's notification center.
package com.erp.notification.api;

import com.erp.notification.model.InAppNotification;
import com.erp.notification.service.InAppNotificationService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/in-app")
public class InAppNotificationsController {

    private final InAppNotificationService service;

    public InAppNotificationsController(InAppNotificationService service) {
        this.service = service;
    }

    public record InAppView(String id, String title, String body, boolean read, String createdAt) {
        static InAppView of(InAppNotification notification) {
            return new InAppView(notification.getId(), notification.getTitle(), notification.getBody(),
                    notification.isRead(), notification.getCreatedAt().toString());
        }
    }

    @GetMapping("/my")
    public List<InAppView> my() {
        AuthContext context = AuthContext.current().orElseThrow();
        return service.myNotifications(context.tenantId(), context.userId()).stream()
                .map(InAppView::of).toList();
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        service.markRead(id, context.tenantId(), context.userId());
    }
}
