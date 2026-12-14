// NotificationService: dispatches notifications over the requested channel and records the outcome.
package com.erp.notification.service;

import com.erp.notification.email.EmailSender;
import com.erp.notification.model.Notification;
import com.erp.notification.repository.NotificationRepository;
import com.erp.notification.sms.SmsSender;
import com.erp.shared.exception.BadRequestException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final SmsSender sms;
    private final EmailSender email;

    public NotificationService(NotificationRepository notifications, SmsSender sms, EmailSender email) {
        this.notifications = notifications;
        this.sms = sms;
        this.email = email;
    }

    public Notification send(String tenantId, String channel, String recipient, String subject, String body) {
        Notification notification = new Notification(tenantId, channel, recipient, subject, body);
        boolean delivered = switch (channel) {
            case "SMS" -> sms.send(recipient, body);
            case "EMAIL" -> email.send(recipient, subject == null ? "ERP notification" : subject, body);
            default -> throw new BadRequestException("unknown channel " + channel);
        };
        if (delivered) {
            notification.markSent();
        } else {
            notification.markFailed("provider rejected or failed");
        }
        return notifications.save(notification);
    }

    public List<Notification> history(String tenantId) {
        return notifications.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }
}
