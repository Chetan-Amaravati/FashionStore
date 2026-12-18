package com.fashionstore.service;

import com.fashionstore.config.AppConfig;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

/**
 * Transactional email sender backed by Jakarta Mail via SMTP environment variables.
 * When SMTP_HOST is not configured (e.g. local dev/test), logs a non-production preview cleanly.
 */
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    public boolean isSmtpConfigured() {
        String host = AppConfig.get("SMTP_HOST", "");
        return host != null && !host.isBlank();
    }

    public void sendEmailVerification(String recipientEmail, String recipientName, String verificationLink) {
        String subject = "Verify your FashionStore email address";
        String body = """
                <div style="font-family:Inter,Arial,sans-serif;max-width:560px;margin:0 auto;padding:24px;background:#ffffff;border:1px solid #ece8e0;border-radius:12px;">
                  <h2 style="color:#1C1C1C;margin-top:0;">Welcome to FashionStore, %s</h2>
                  <p style="color:#444;line-height:1.6;">Please confirm your email address using the button below. This link expires in 24 hours.</p>
                  <p style="margin:28px 0;">
                    <a href="%s" style="background:#C9A96E;color:#ffffff;padding:12px 28px;border-radius:25px;text-decoration:none;font-weight:600;">Verify Email</a>
                  </p>
                  <p style="color:#888;font-size:12px;">Or copy this link: %s</p>
                </div>
                """.formatted(escapeHtml(recipientName), verificationLink, escapeHtml(verificationLink));
        sendHtml(recipientEmail, subject, body, verificationLink);
    }

    public void sendPasswordReset(String recipientEmail, String recipientName, String resetLink) {
        String subject = "Reset your FashionStore password";
        String body = """
                <div style="font-family:Inter,Arial,sans-serif;max-width:560px;margin:0 auto;padding:24px;background:#ffffff;border:1px solid #ece8e0;border-radius:12px;">
                  <h2 style="color:#1C1C1C;margin-top:0;">Password Reset Request</h2>
                  <p style="color:#444;line-height:1.6;">Hi %s, click the button below to set a new password. This single-use link expires in 30 minutes.</p>
                  <p style="margin:28px 0;">
                    <a href="%s" style="background:#1C1C1C;color:#ffffff;padding:12px 28px;border-radius:25px;text-decoration:none;font-weight:600;">Reset Password</a>
                  </p>
                  <p style="color:#888;font-size:12px;">If you did not request a reset, you can safely ignore this email.</p>
                </div>
                """.formatted(escapeHtml(recipientName), resetLink);
        sendHtml(recipientEmail, subject, body, resetLink);
    }

    public void sendBackInStockAlert(String recipientEmail, String productName, String variantLabel, String productLink) {
        String subject = productName + " is back in stock!";
        String body = """
                <div style="font-family:Inter,Arial,sans-serif;max-width:560px;margin:0 auto;padding:24px;background:#ffffff;border:1px solid #ece8e0;border-radius:12px;">
                  <h2 style="color:#1C1C1C;margin-top:0;">Back in Stock: %s</h2>
                  <p style="color:#444;line-height:1.6;">The %s variant (%s) you subscribed to is available again.</p>
                  <p style="margin:28px 0;">
                    <a href="%s" style="background:#C9A96E;color:#ffffff;padding:12px 28px;border-radius:25px;text-decoration:none;font-weight:600;">Shop Now</a>
                  </p>
                </div>
                """.formatted(escapeHtml(productName), escapeHtml(productName), escapeHtml(variantLabel), productLink);
        sendHtml(recipientEmail, subject, body, productLink);
    }

    protected void sendHtml(String to, String subject, String htmlBody, String actionLinkForDevLog) {
        if (!isSmtpConfigured()) {
            log.info("[DEV EMAIL FALLBACK] To={} | Subject='{}' | ActionLink={}", to, subject, actionLinkForDevLog);
            return;
        }

        String host = AppConfig.get("SMTP_HOST", "");
        int port = AppConfig.getInt("SMTP_PORT", 587);
        String username = AppConfig.get("SMTP_USER", "");
        String password = AppConfig.get("SMTP_PASSWORD", "");
        String from = AppConfig.get("SMTP_FROM", "no-reply@fashionstore.local");
        boolean tls = AppConfig.getBoolean("SMTP_TLS", true);

        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", String.valueOf(port));
        props.put("mail.smtp.auth", String.valueOf(username != null && !username.isBlank()));
        props.put("mail.smtp.starttls.enable", String.valueOf(tls));
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "5000");

        Session session = (username != null && !username.isBlank())
                ? Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(username, password);
                    }
                })
                : Session.getInstance(props);

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject(subject, "UTF-8");
            message.setContent(htmlBody, "text/html; charset=UTF-8");
            Transport.send(message);
            log.info("Sent email subject='{}' to={}", subject, to);
        } catch (MessagingException e) {
            log.error("Failed to send email to={} subject='{}'", to, subject, e);
        }
    }

    private static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
}
