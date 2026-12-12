package com.leadora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.leadora.domain.Lead;
import com.leadora.repo.LeadRepository;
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
    private OutboundMessageRepository messages;

    private MessageService service;
    private UUID organizationId;
    private UUID leadId;
    private Lead lead;

    @BeforeEach
    void setUp() {
        var environment = new MockEnvironment();
        service = new MessageService(leads, messages, environment, new ObjectMapper(), RestClient.builder(),
                new EmailDeliveryService(environment));
        organizationId = UUID.randomUUID();
        leadId = UUID.randomUUID();
        lead = new Lead();
        lead.setId(leadId);
        lead.setOrganizationId(organizationId);
        lead.setEmail("owner@example.com");
    }

    @Test
    void rejectsEmailWithoutExplicitConsent() {
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));

        assertThrows(ApiException.class, () -> service.send(organizationId, UUID.randomUUID(), leadId,
                new MessageRequest("EMAIL", "Hello", null, null)));

        verify(messages, never()).save(any());
    }

    @Test
    void returnsAuditedFailureWhenEmailProviderIsNotConfigured() {
        lead.setEmailOptIn(true);
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));
        when(messages.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.send(organizationId, UUID.randomUUID(), leadId,
                new MessageRequest("EMAIL", "Hello", null, null));

        assertEquals("FAILED", result.status());
        assertEquals("EMAIL_PROVIDER_NOT_CONFIGURED", result.errorCode());
    }
}
