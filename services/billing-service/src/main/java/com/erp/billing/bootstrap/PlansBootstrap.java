// PlansBootstrap: seeds the default plans at startup.
package com.erp.billing.bootstrap;

import com.erp.billing.service.BillingService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class PlansBootstrap implements ApplicationRunner {

    private final BillingService billing;

    public PlansBootstrap(BillingService billing) {
        this.billing = billing;
    }

    @Override
    public void run(ApplicationArguments args) {
        billing.ensureDefaultPlans();
    }
}
