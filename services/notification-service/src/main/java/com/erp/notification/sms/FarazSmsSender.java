// FarazSmsSender: plain-text SMS delivery through the shared farazsms client.
package com.erp.notification.sms;

import com.erp.shared.sms.FarazSmsClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class FarazSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(FarazSmsSender.class);

    private final FarazSmsClient client;

    public FarazSmsSender(FarazSmsClient client) {
        this.client = client;
    }

    @Override
    public boolean send(String phone, String message) {
        boolean sent = client.sendText(phone, message);
        if (!sent) {
            log.error("notification SMS failed for phone={}", phone);
        }
        return sent;
    }
}
