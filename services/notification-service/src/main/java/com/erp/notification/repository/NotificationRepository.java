// NotificationRepository: persistence for delivery history.
package com.erp.notification.repository;

import com.erp.notification.model.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, String> {

    List<Notification> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
