package com.leadora.service;

import jakarta.mail.MessagingException;
import org.springframework.core.env.Environment;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailDeliveryService {
    private final Environment environment;

    public EmailDeliveryService(Environment environment) {
        this.environment = environment;
    }

    public boolean isConfigured() {
        return has("SMTP_HOST") && has("SMTP_FROM") && (!has("SMTP_USERNAME") || has("SMTP_PASSWORD"));
    }

    public void send(String recipient, String subject, String body) {
        if (!isConfigured()) throw new MessagingProviderException("EMAIL_PROVIDER_NOT_CONFIGURED");
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(environment.getRequiredProperty("SMTP_HOST"));
        sender.setPort(environment.getProperty("SMTP_PORT", Integer.class, 587));
        sender.setUsername(environment.getProperty("SMTP_USERNAME", ""));
        sender.setPassword(normalizePassword(sender.getHost(), environment.getProperty("SMTP_PASSWORD", "")));
        sender.getJavaMailProperties().put("mail.smtp.auth", has("SMTP_USERNAME"));
        sender.getJavaMailProperties().put("mail.smtp.starttls.enable",
                environment.getProperty("SMTP_STARTTLS", Boolean.class, true));

        try {
            var mime = sender.createMimeMessage();
            var helper = new MimeMessageHelper(mime, "UTF-8");
            helper.setFrom(environment.getRequiredProperty("SMTP_FROM"));
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(body, false);
            sender.send(mime);
        } catch (MailAuthenticationException e) {
            throw new MessagingProviderException("EMAIL_AUTHENTICATION_FAILED", e);
        } catch (MessagingException | MailException e) {
            throw new MessagingProviderException("EMAIL_DELIVERY_FAILED", e);
        }
    }

    private boolean has(String property) {
        String value = environment.getProperty(property);
        return value != null && !value.isBlank();
    }

    static String normalizePassword(String host, String password) {
        if ("smtp.gmail.com".equalsIgnoreCase(host) && password.matches("[a-zA-Z]{4}(?:\\s+[a-zA-Z]{4}){3}")) {
            return password.replaceAll("\\s+", "");
        }
        return password;
    }
}
