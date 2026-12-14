package com.leadora.service;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

class CompanyRegistrationNotificationTest {
    @Test
    void sendsCompanyAndAdminDetails() {
        EmailDeliveryService email = mock(EmailDeliveryService.class);
        var notification = new CompanyRegistrationNotification(email, "support@example.test");
        var event = new CompanyRegisteredEvent(UUID.randomUUID(), "Example", "Owner", "owner@example.test");

        notification.notify(event);

        verify(email).send("support@example.test", "New LeadOra company registration",
                "Company: Example\nAdmin: Owner\nEmail: owner@example.test");
    }

    @Test
    void deliveryFailureDoesNotFailRegistration() {
        EmailDeliveryService email = mock(EmailDeliveryService.class);
        var notification = new CompanyRegistrationNotification(email, "support@example.test");
        var event = new CompanyRegisteredEvent(UUID.randomUUID(), "Example", "Owner", "owner@example.test");
        doThrow(new MessagingProviderException("EMAIL_DELIVERY_FAILED")).when(email)
                .send("support@example.test", "New LeadOra company registration",
                        "Company: Example\nAdmin: Owner\nEmail: owner@example.test");

        assertDoesNotThrow(() -> notification.notify(event));
    }

    @Test
    void sendsOnlyAfterRegistrationCommits() {
        EmailDeliveryService email = mock(EmailDeliveryService.class);
        var event = new CompanyRegisteredEvent(UUID.randomUUID(), "Example", "Owner", "owner@example.test");
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(TransactionTestConfig.class);
            context.registerBean(CompanyRegistrationNotification.class,
                    () -> new CompanyRegistrationNotification(email, "support@example.test"));
            context.refresh();
            var transactions = new TransactionTemplate(new TestTransactionManager());
            transactions.executeWithoutResult(status -> {
                context.publishEvent(event);
                verifyNoInteractions(email);
                status.setRollbackOnly();
            });
            verifyNoInteractions(email);
            transactions.executeWithoutResult(status -> {
                context.publishEvent(event);
                verifyNoInteractions(email);
            });
            verify(email).send("support@example.test", "New LeadOra company registration",
                    "Company: Example\nAdmin: Owner\nEmail: owner@example.test");
        }
    }

    @Configuration
    @EnableTransactionManagement
    static class TransactionTestConfig {}

    private static class TestTransactionManager extends AbstractPlatformTransactionManager {
        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object transaction, TransactionDefinition definition) {}
        @Override protected void doCommit(DefaultTransactionStatus status) {}
        @Override protected void doRollback(DefaultTransactionStatus status) {}
    }
}
