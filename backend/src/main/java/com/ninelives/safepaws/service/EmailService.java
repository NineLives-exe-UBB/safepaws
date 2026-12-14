package com.ninelives.safepaws.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;

/**
 * Sends HTML emails using the shared SafePaws layout. When called inside an active transaction,
 * sending is deferred until after commit so rolled-back actions never send emails. Failures are
 * logged without the body and never thrown.
 */
@Service
public class EmailService {

    static final String SENDER = "SafePaws <no-reply@safepaws.dev>";
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Sends an HTML email after the current transaction commits (or immediately if none is active).
     * Never throws; any failure is logged without the body.
     */
    public void send(String to, String subject, String htmlBody) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    doSend(to, subject, htmlBody);
                }
            });
        } else {
            doSend(to, subject, htmlBody);
        }
    }

    /**
     * Wraps inner HTML content in the shared SafePaws email layout (header, content, footer).
     */
    public static String wrapInLayout(String content) {
        String safeContent = content == null ? "" : content;
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                </head>
                <body style="margin:0;padding:0;background-color:#f4f7f7;font-family:Arial,Helvetica,sans-serif;color:#222222;">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="padding:24px 12px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="600" cellspacing="0" cellpadding="0" style="max-width:600px;width:100%%;background-color:#ffffff;border-radius:8px;overflow:hidden;border:1px solid #d9e2e2;">
                          <tr>
                            <td style="background-color:#2f5d62;padding:20px 28px;color:#ffffff;">
                              <span style="font-size:22px;font-weight:bold;letter-spacing:0.3px;">&#128062; SafePaws</span>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:28px;font-size:15px;line-height:1.6;color:#222222;">
                              %s
                            </td>
                          </tr>
                          <tr>
                            <td style="background-color:#eef5f4;padding:18px 28px;font-size:13px;line-height:1.5;color:#555555;border-top:1px solid #d9e2e2;">
                              <div>The SafePaws team · NineLives.exe</div>
                              <div style="margin-top:4px;color:#6b7777;">This is a demo. No real payment was made.</div>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(safeContent);
    }

    private void doSend(String to, String subject, String htmlBody) {
        try {
            String fullHtml = isFullHtml(htmlBody) ? htmlBody : wrapInLayout(htmlBody);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            helper.setFrom(SENDER);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(fullHtml, true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("Failed to send email to {} with subject '{}': {}", to, subject, ex.getMessage());
        }
    }

    private static boolean isFullHtml(String htmlBody) {
        return htmlBody != null && htmlBody.stripLeading().toLowerCase().startsWith("<!doctype html");
    }
}
