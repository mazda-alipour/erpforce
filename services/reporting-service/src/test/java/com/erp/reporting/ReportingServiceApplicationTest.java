// ReportingServiceApplicationTest: boots the full spring context on an in-memory database.
package com.erp.reporting;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest
class ReportingServiceApplicationTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void contextStarts() {
        assertThat(context).isNotNull();
    }
}
