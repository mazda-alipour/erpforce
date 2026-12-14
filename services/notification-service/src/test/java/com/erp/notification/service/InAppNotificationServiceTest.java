// InAppNotificationServiceTest: ownership checks and read marking.
package com.erp.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.erp.notification.model.InAppNotification;
import com.erp.notification.repository.InAppNotificationRepository;
import com.erp.shared.exception.ForbiddenException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InAppNotificationServiceTest {

    private InAppNotificationRepository repository;
    private InAppNotificationService service;

    @BeforeEach
    void setUp() {
        repository = mock(InAppNotificationRepository.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new InAppNotificationService(repository);
    }

    @Test
    void createsUnreadNotification() {
        InAppNotification notification = service.create("tenant-1", "user-1", "title", "body");
        assertThat(notification.isRead()).isFalse();
        assertThat(notification.getUserId()).isEqualTo("user-1");
    }

    @Test
    void marksOwnNotificationRead() {
        InAppNotification notification = new InAppNotification("tenant-1", "user-1", "t", "b");
        when(repository.findById("n-1")).thenReturn(Optional.of(notification));
        service.markRead("n-1", "tenant-1", "user-1");
        assertThat(notification.isRead()).isTrue();
    }

    @Test
    void rejectsOtherUsersNotification() {
        InAppNotification notification = new InAppNotification("tenant-1", "user-9", "t", "b");
        when(repository.findById("n-1")).thenReturn(Optional.of(notification));
        assertThatThrownBy(() -> service.markRead("n-1", "tenant-1", "user-1"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void listsOnlyCurrentUserNotifications() {
        when(repository.findByTenantIdAndUserIdOrderByCreatedAtDesc("tenant-1", "user-1"))
                .thenReturn(List.of(new InAppNotification("tenant-1", "user-1", "t", "b")));
        assertThat(service.myNotifications("tenant-1", "user-1")).hasSize(1);
    }
}
