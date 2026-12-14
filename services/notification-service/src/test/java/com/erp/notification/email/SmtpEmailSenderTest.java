// SmtpEmailSenderTest: SMTP failure is reported as a boolean, success as true.
package com.erp.notification.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpEmailSenderTest {

    @Test
    void sendsMessageWithFromSubjectAndBody() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        SmtpEmailSender sender = new SmtpEmailSender(mailSender, "erp@example.com");
        boolean sent = sender.send("a@b.com", "hello", "body");
        assertThat(sent).isTrue();
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void smtpFailureIsReportedAsFalse() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new RuntimeException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));
        SmtpEmailSender sender = new SmtpEmailSender(mailSender, "erp@example.com");
        assertThat(sender.send("a@b.com", "hello", "body")).isFalse();
    }
}
