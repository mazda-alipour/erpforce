// GlobalExceptionHandlerTest: shared error shape across simulated controllers.
package com.erp.shared.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.shared.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @RestController
    static class ThrowingController {
        @GetMapping("/boom-not-found")
        public String notFound() {
            throw new NotFoundException("thing 42 missing");
        }

        @GetMapping("/boom-unexpected")
        public String unexpected() {
            throw new IllegalStateException("bad state");
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void apiExceptionBecomesStructuredNotFound() throws Exception {
        String body = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/boom-not-found"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"code\":\"NOT_FOUND\"");
        assertThat(body).contains("thing 42 missing");
        assertThat(body).contains("\"requestId\"");
        assertThat(body).contains("\"timestamp\"");
    }

    @Test
    void unexpectedExceptionBecomesInternalError() throws Exception {
        String body = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/boom-unexpected"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"code\":\"INTERNAL\"");
    }
}
