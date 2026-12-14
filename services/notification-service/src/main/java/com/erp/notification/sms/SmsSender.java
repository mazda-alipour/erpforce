// SmsSender: abstraction over SMS delivery used by the notification dispatcher.
package com.erp.notification.sms;

public interface SmsSender {

    boolean send(String phone, String message);
}
