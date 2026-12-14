// SmsConfig: builds the shared farazsms client from environment configuration.
package com.erp.notification.config;

import com.erp.shared.sms.FarazSmsClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SmsConfig {

    @Bean
    public FarazSmsClient farazSmsClient(org.springframework.web.client.RestTemplate restTemplate,
                                         @Value("${erp.sms.base-url:https://api2.ippanel.com}") String baseUrl,
                                         @Value("${erp.sms.api-key:}") String apiKey,
                                         @Value("${erp.sms.sender:}") String sender) {
        return new FarazSmsClient(restTemplate, baseUrl, apiKey, sender);
    }
}
