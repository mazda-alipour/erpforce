// CorrelationFilterTest: request id generation, echoing and MDC lifecycle.
package com.erp.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationFilterTest {

    private final CorrelationFilter filter = new CorrelationFilter();

    @Test
    void generatesRequestIdWhenMissing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        assertThat(response.getHeader("X-Request-Id")).isNotBlank();
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void echoesIncomingRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/health");
        request.addHeader("X-Request-Id", "req-42");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-42");
    }

    @Test
    void putsRequestIdAndTenantIntoMdcDuringChainAndClearsAfter() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/health");
        request.addHeader("X-Request-Id", "req-42");
        request.addHeader("X-Tenant-Id", "tenant-9");
        String[] observed = new String[2];
        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
                    throws java.io.IOException, jakarta.servlet.ServletException {
                observed[0] = MDC.get("requestId");
                observed[1] = MDC.get("tenantId");
            }
        };
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(observed[0]).isEqualTo("req-42");
        assertThat(observed[1]).isEqualTo("tenant-9");
        assertThat(MDC.get("requestId")).isNull();
        assertThat(MDC.get("tenantId")).isNull();
    }
}
