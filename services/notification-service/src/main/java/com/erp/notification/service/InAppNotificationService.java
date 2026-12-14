// InAppNotificationService: per-user notification center with read tracking.
package com.erp.notification.service;

import com.erp.notification.model.InAppNotification;
import com.erp.notification.repository.InAppNotificationRepository;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class InAppNotificationService {

    private final InAppNotificationRepository repository;

    public InAppNotificationService(InAppNotificationRepository repository) {
        this.repository = repository;
    }

    public InAppNotification create(String tenantId, String userId, String title, String body) {
        return repository.save(new InAppNotification(tenantId, userId, title, body));
    }

    public List<InAppNotification> myNotifications(String tenantId, String userId) {
        return repository.findByTenantIdAndUserIdOrderByCreatedAtDesc(tenantId, userId);
    }

    public void markRead(String id, String tenantId, String userId) {
        InAppNotification notification = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("notification not found"));
        if (!notification.getUserId().equals(userId) || !notification.getTenantId().equals(tenantId)) {
            throw new ForbiddenException("notification belongs to another user");
        }
        notification.markRead();
        repository.save(notification);
    }
}
