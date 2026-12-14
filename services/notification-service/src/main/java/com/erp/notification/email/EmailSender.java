// EmailSender: abstraction over email delivery used by the notification dispatcher.
package com.erp.notification.email;

public interface EmailSender {

    boolean send(String to, String subject, String body);
}
