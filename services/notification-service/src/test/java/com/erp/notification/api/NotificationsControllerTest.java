// NotificationsControllerTest: HTTP contract of send and history endpoints.
package com.erp.notification.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.erp.notification.model.Notification;
import com.erp.notification.service.NotificationService;
import com.erp.shared.security.AuthContext;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class NotificationsControllerTest {

    private NotificationService notifications;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        notifications = mock(NotificationService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new NotificationsController(notifications)).build();
        AuthContext.set(new AuthContext("user-1", "tenant-1", Set.of(), Set.of("notification.write")));
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void sendReturnsCreatedDeliveryRecord() throws Exception {
        when(notifications.send(eq("tenant-1"), eq("SMS"), eq("0912"), any(), eq("hi")))
                .thenReturn(new Notification("tenant-1", "SMS", "0912", null, "hi"));
        String body = mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"SMS\",\"recipient\":\"0912\",\"body\":\"hi\"}"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"channel\":\"SMS\"");
    }
}
