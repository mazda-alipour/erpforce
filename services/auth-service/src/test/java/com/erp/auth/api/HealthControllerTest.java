// HealthControllerTest: liveness contract consumed by the core registry.
package com.erp.auth.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class HealthControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new HealthController("auth-service")).build();
    }

    @Test
    void healthReturnsUp() throws Exception {
        String body = mockMvc.perform(get("/api/v1/health")).andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"status\":\"UP\"");
        assertThat(body).contains("\"service\":\"auth-service\"");
    }
}
