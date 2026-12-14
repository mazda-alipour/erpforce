// AuthServiceContextTest: boots the full spring context on an in-memory database to prove wiring.
package com.erp.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.ApplicationContext;

@SpringBootTest
class AuthServiceContextTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void contextStartsWithSharedSecurityBeans() {
        assertThat(context.getBean(com.erp.shared.security.JwtVerifier.class)).isNotNull();
        assertThat(context.getBeansOfType(FilterRegistrationBean.class).values().stream()
                .anyMatch(bean -> bean.getFilter() instanceof com.erp.shared.security.CorrelationFilter))
                .isTrue();
    }
}
