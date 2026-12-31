package com.lumi.assistant.service.mail;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Unit tests for the mail sender implementations — no Spring context, no SMTP. */
class PasswordResetMailSenderTest {

    @SuppressWarnings("unchecked")
    private static ObjectProvider<JavaMailSender> provider(JavaMailSender sender) {
        ObjectProvider<JavaMailSender> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(sender);
        return p;
    }

    @Test
    void smtpSenderIsNotConfiguredWhenDisabled() {
        SmtpPasswordResetMailSender s = new SmtpPasswordResetMailSender(
                provider(mock(JavaMailSender.class)), false,
                "no-reply@lumi.example.com", "smtp.example.com");
        assertFalse(s.isConfigured());
        assertFalse(s.send("user@example.com", "https://app.example.com/reset?token=abc"));
    }

    @Test
    void smtpSenderIsNotConfiguredWithoutHostOrFrom() {
        assertFalse(new SmtpPasswordResetMailSender(
                provider(mock(JavaMailSender.class)), true,
                "no-reply@lumi.example.com", "").isConfigured());
        assertFalse(new SmtpPasswordResetMailSender(
                provider(mock(JavaMailSender.class)), true,
                "", "smtp.example.com").isConfigured());
    }

    @Test
    void smtpSenderIsNotConfiguredWithoutJavaMailSenderBean() {
        assertFalse(new SmtpPasswordResetMailSender(
                provider(null), true, "no-reply@lumi.example.com", "smtp.example.com").isConfigured());
    }

    @Test
    void smtpSenderSendsAndReturnsTrue() {
        JavaMailSender mail = mock(JavaMailSender.class);
        SmtpPasswordResetMailSender s = new SmtpPasswordResetMailSender(
                provider(mail), true, "no-reply@lumi.example.com", "smtp.example.com");
        assertTrue(s.isConfigured());
        assertTrue(s.send("user@example.com", "https://app.example.com/reset?token=abc"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captor.capture());
        assertEquals("user@example.com", captor.getValue().getTo()[0]);
        assertTrue(captor.getValue().getText().contains("https://app.example.com/reset?token=abc"));
    }

    @Test
    void smtpSenderReturnsFalseWhenTransportThrows() {
        JavaMailSender mail = mock(JavaMailSender.class);
        doThrow(new MailSendException("smtp down")).when(mail).send(any(SimpleMailMessage.class));
        SmtpPasswordResetMailSender s = new SmtpPasswordResetMailSender(
                provider(mail), true, "no-reply@lumi.example.com", "smtp.example.com");
        assertFalse(s.send("user@example.com", "https://app.example.com/reset?token=abc"));
    }

    @Test
    void smtpSenderReturnsFalseOnAuthenticationFailure() {
        JavaMailSender mail = mock(JavaMailSender.class);
        doThrow(new MailAuthenticationException("535 authentication failed for user smtp-user"))
                .when(mail).send(any(SimpleMailMessage.class));
        SmtpPasswordResetMailSender s = new SmtpPasswordResetMailSender(
                provider(mail), true, "no-reply@lumi.example.com", "smtp.example.com");
        assertFalse(s.send("user@example.com", "https://app.example.com/reset?token=secret-token"));
    }

    @Test
    void smtpSenderReturnsFalseOnConnectionFailure() {
        JavaMailSender mail = mock(JavaMailSender.class);
        doThrow(new MailSendException("Could not connect to SMTP host: smtp.example.com, port: 587"))
                .when(mail).send(any(SimpleMailMessage.class));
        SmtpPasswordResetMailSender s = new SmtpPasswordResetMailSender(
                provider(mail), true, "no-reply@lumi.example.com", "smtp.example.com");
        assertFalse(s.send("user@example.com", "https://app.example.com/reset?token=secret-token"));
    }

    @Test
    void smtpSenderLogsNoTokenLinkOrPasswordOnFailure() {
        JavaMailSender mail = mock(JavaMailSender.class);
        doThrow(new MailAuthenticationException("535 auth failed password=hunter2"))
                .when(mail).send(any(SimpleMailMessage.class));
        SmtpPasswordResetMailSender s = new SmtpPasswordResetMailSender(
                provider(mail), true, "no-reply@lumi.example.com", "smtp.example.com");

        Logger logger = (Logger) LoggerFactory.getLogger(SmtpPasswordResetMailSender.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            assertFalse(s.send("user@example.com", "https://app.example.com/reset?token=secret-token"));
        } finally {
            logger.detachAppender(appender);
        }
        String logged = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.joining("\n"));
        assertFalse(logged.contains("secret-token"));
        assertFalse(logged.contains("https://app.example.com/reset"));
        assertFalse(logged.contains("hunter2"));
        assertTrue(logged.contains("MailAuthenticationException"));
    }

    @Test
    void primarySmtpSenderWinsInjectionOverNoOp() {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext()) {
            ctx.registerBean(JavaMailSender.class, () -> mock(JavaMailSender.class));
            ctx.register(SmtpPasswordResetMailSender.class, NoOpPasswordResetMailSender.class);
            ctx.refresh();
            PasswordResetMailSender resolved = ctx.getBean(PasswordResetMailSender.class);
            assertInstanceOf(SmtpPasswordResetMailSender.class, resolved);
            assertEquals(2, ctx.getBeansOfType(PasswordResetMailSender.class).size());
        }
    }

    @Test
    void noOpSenderIsNeverConfiguredAndNeverSends() {
        NoOpPasswordResetMailSender s = new NoOpPasswordResetMailSender(true);
        assertFalse(s.isConfigured());
        assertFalse(s.send("user@example.com", "https://app.example.com/reset?token=abc"));
    }
}
