package com.leadora.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CompanyRegistrationNotification {
    private static final Logger log = LoggerFactory.getLogger(CompanyRegistrationNotification.class);
    private final EmailDeliveryService email;
    private final String recipient;

    public CompanyRegistrationNotification(EmailDeliveryService email,
            @Value("${PLATFORM_ADMIN_NOTIFICATION_EMAIL:techlink.connect@gmail.com}") String recipient) {
        this.email = email;
        this.recipient = recipient;
    }

    @TransactionalEventListener
    public void notify(CompanyRegisteredEvent event) {
        try {
            email.send(recipient, "New LeadOra company registration",
                    "Company: " + event.companyName() + "\n"
                            + "Admin: " + event.adminName() + "\n"
                            + "Email: " + event.adminEmail());
        } catch (MessagingProviderException e) {
            log.error("Registration notification failed for organization {}: {}", event.organizationId(), e.code());
        }
    }
}
