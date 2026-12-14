// InAppNotificationRepository: persistence for the user notification center.
package com.erp.notification.repository;

import com.erp.notification.model.InAppNotification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InAppNotificationRepository extends JpaRepository<InAppNotification, String> {

    List<InAppNotification> findByTenantIdAndUserIdOrderByCreatedAtDesc(String tenantId, String userId);
}
