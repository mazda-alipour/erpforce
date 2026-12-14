// NotificationServiceTest: channel dispatch and outcome recording.
package com.erp.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.erp.notification.email.EmailSender;
import com.erp.notification.model.Notification;
import com.erp.notification.repository.NotificationRepository;
import com.erp.notification.sms.SmsSender;
import com.erp.shared.exception.BadRequestException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    private NotificationRepository repository;
    private SmsSender sms;
    private EmailSender email;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationRepository.class);
        sms = mock(SmsSender.class);
        email = mock(EmailSender.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new NotificationService(repository, sms, email);
    }

    @Test
    void smsDeliveryIsRecordedAsSent() {
        when(sms.send("0912", "hello")).thenReturn(true);
        Notification notification = service.send("tenant-1", "SMS", "0912", null, "hello");
        assertThat(notification.getStatus()).isEqualTo("SENT");
        assertThat(notification.getSentAt()).isNotNull();
    }

    @Test
    void failedSmsIsRecordedAsFailedWithError() {
        when(sms.send("0912", "hello")).thenReturn(false);
        Notification notification = service.send("tenant-1", "SMS", "0912", null, "hello");
        assertThat(notification.getStatus()).isEqualTo("FAILED");
        assertThat(notification.getError()).isNotBlank();
    }

    @Test
    void emailDeliveryUsesSubject() {
        when(email.send("a@b.com", "welcome", "hello")).thenReturn(true);
        Notification notification = service.send("tenant-1", "EMAIL", "a@b.com", "welcome", "hello");
        assertThat(notification.getStatus()).isEqualTo("SENT");
        verify(email).send("a@b.com", "welcome", "hello");
    }

    @Test
    void unknownChannelIsRejected() {
        assertThatThrownBy(() -> service.send("tenant-1", "FAX", "1", null, "x"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void historyIsScopedToTenant() {
        when(repository.findByTenantIdOrderByCreatedAtDesc("tenant-1"))
                .thenReturn(List.of(new Notification("tenant-1", "SMS", "0912", null, "x")));
        assertThat(service.history("tenant-1")).hasSize(1);
    }
}
