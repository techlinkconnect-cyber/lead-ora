package com.leadora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.leadora.domain.Lead;
import com.leadora.domain.Organization;
import com.leadora.repo.LeadRepository;
import com.leadora.repo.OrganizationRepository;
import com.leadora.repo.OutboundMessageRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.MessageRequest;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.client.RestClient;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {
    @Mock
    private LeadRepository leads;
    @Mock
    private OrganizationRepository organizations;
    @Mock
    private OutboundMessageRepository messages;

    private MessageService service;
    private MockEnvironment environment;
    private UUID organizationId;
    private UUID leadId;
    private Lead lead;

    @BeforeEach
    void setUp() {
        environment = new MockEnvironment();
        service = new MessageService(leads, organizations, messages, environment, new ObjectMapper(), RestClient.builder(),
                new EmailDeliveryService(environment));
        organizationId = UUID.randomUUID();
        leadId = UUID.randomUUID();
        lead = new Lead();
        lead.setId(leadId);
        lead.setOrganizationId(organizationId);
        lead.setEmail("owner@example.com");
    }

    @Test
    void allowsEmailWithoutRecordedConsent() {
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));
        when(messages.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        Organization org = new Organization();
        org.setName("Example company");
        when(organizations.findById(organizationId)).thenReturn(Optional.of(org));

        var result = service.send(organizationId, UUID.randomUUID(), leadId,
                new MessageRequest("EMAIL", "Hello", null, null));

        assertEquals("FAILED", result.status());
        assertEquals("EMAIL_PROVIDER_NOT_CONFIGURED", result.errorCode());
    }

    @Test
    void emailSubjectUsesTheCurrentOrganizationName() {
        EmailDeliveryService delivery = mock(EmailDeliveryService.class);
        service = new MessageService(leads, organizations, messages, environment, new ObjectMapper(),
                RestClient.builder(), delivery);
        Organization org = new Organization();
        org.setName("Example\r\nCompany");
        when(organizations.findById(organizationId)).thenReturn(Optional.of(org));
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));
        when(messages.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.send(organizationId, UUID.randomUUID(), leadId,
                new MessageRequest("EMAIL", "Hello", null, null));

        assertEquals("SENT", result.status());
        verify(delivery).send("owner@example.com", "A message from Example Company", "Hello");
        org.setName("Renamed company");
        service.send(organizationId, UUID.randomUUID(), leadId, new MessageRequest("EMAIL", "Hello again", null, null));
        verify(delivery).send("owner@example.com", "A message from Renamed company", "Hello again");
    }

    @Test
    void reportsMissingOrganizationInsteadOfSendingAnEmail() {
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));
        when(organizations.findById(organizationId)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.send(organizationId, UUID.randomUUID(), leadId,
                new MessageRequest("EMAIL", "Hello", null, null)));
    }

    @Test
    void allowsWhatsAppWithoutRecordedConsent() {
        lead.setPhone("+15551234567");
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));
        when(messages.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.send(organizationId, UUID.randomUUID(), leadId,
                new MessageRequest("WHATSAPP", "Hello", "test_template", "en_US"));

        assertEquals("FAILED", result.status());
        assertEquals("WHATSAPP_PROVIDER_NOT_CONFIGURED", result.errorCode());
    }

    @Test
    void authenticatedSmtpRequiresAPassword() {
        environment.setProperty("SMTP_HOST", "smtp.example.test");
        environment.setProperty("SMTP_FROM", "sender@example.test");
        environment.setProperty("SMTP_USERNAME", "sender@example.test");
        var delivery = new EmailDeliveryService(environment);

        assertFalse(delivery.isConfigured());
        environment.setProperty("SMTP_PASSWORD", "test-password");
        assertTrue(delivery.isConfigured());
    }

    @Test
    void unauthenticatedSmtpRelayDoesNotRequireAPassword() {
        environment.setProperty("SMTP_HOST", "smtp.example.test");
        environment.setProperty("SMTP_FROM", "sender@example.test");

        assertTrue(new EmailDeliveryService(environment).isConfigured());
    }

    @Test
    void normalizesOnlyGroupedGmailAppPasswords() {
        String grouped = "abcd efgh ijkl mnop";
        assertEquals("abcdefghijklmnop", EmailDeliveryService.normalizePassword("smtp.gmail.com", grouped));
        assertEquals(grouped, EmailDeliveryService.normalizePassword("smtp.example.test", grouped));
        assertEquals("custom password", EmailDeliveryService.normalizePassword("smtp.gmail.com", "custom password"));
    }
}
