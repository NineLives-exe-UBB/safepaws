package com.ninelives.safepaws.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;

    @AfterEach
    void clearTransactionSync() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    private MimeMessage newMimeMessage() {
        return new MimeMessage(Session.getInstance(new Properties()));
    }

    @Test
    void wrapInLayoutIncludesHeaderContentAndRequiredFooter() {
        String html = EmailService.wrapInLayout("<p>Order confirmed</p>");

        assertThat(html)
                .contains("SafePaws")
                .contains("<p>Order confirmed</p>")
                .contains("The SafePaws team · NineLives.exe")
                .contains("This is a demo. No real payment was made.");
    }

    @Test
    void sendSendsMimeMessageWithSharedLayoutAndSender() throws Exception {
        MimeMessage mimeMessage = newMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService.send("ana@safepaws.dev", "Test subject", "<p>Hello Ana</p>");

        verify(mailSender).send(mimeMessage);
        assertThat(mimeMessage.getFrom()[0].toString()).isEqualTo("SafePaws <no-reply@safepaws.dev>");
        assertThat(mimeMessage.getAllRecipients()[0].toString()).isEqualTo("ana@safepaws.dev");
        assertThat(mimeMessage.getSubject()).isEqualTo("Test subject");
        assertThat(mimeMessage.getContent().toString())
                .contains("<p>Hello Ana</p>")
                .contains("The SafePaws team · NineLives.exe")
                .contains("This is a demo. No real payment was made.");
    }

    @Test
    void sendNeverThrowsWhenMailSenderFails() {
        MimeMessage mimeMessage = newMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(MimeMessage.class));

        assertThatCode(() -> emailService.send("ana@safepaws.dev", "Subject", "<p>Secret body</p>"))
                .doesNotThrowAnyException();
    }

    @Test
    void sendDefersUntilTransactionCommits() {
        MimeMessage mimeMessage = newMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);

        emailService.send("ana@safepaws.dev", "After commit", "<p>Committed</p>");

        // Not sent yet while transaction is still open
        verify(mailSender, never()).send(any(MimeMessage.class));

        for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
            sync.afterCommit();
        }

        verify(mailSender).send(mimeMessage);
    }
}
