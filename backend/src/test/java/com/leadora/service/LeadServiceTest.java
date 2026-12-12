package com.leadora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.leadora.domain.BusinessVerificationStatus;
import com.leadora.domain.Lead;
import com.leadora.repo.LeadRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.LeadRequest;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class LeadServiceTest {
    @Mock
    private LeadRepository leads;

    private LeadService service;
    private UUID organizationId;
    private UUID leadId;
    private Lead lead;

    @BeforeEach
    void setUp() {
        service = new LeadService(leads);
        organizationId = UUID.randomUUID();
        leadId = UUID.randomUUID();
        lead = new Lead();
        lead.setId(leadId);
        lead.setOrganizationId(organizationId);
        lead.setName("Asha Rao");
    }

    @Test
    void onlyVerifiesBusinessWhenSourceUrlIsPresent() {
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));

        ApiException error = assertThrows(ApiException.class, () -> service.setVerification(
                organizationId, leadId, UUID.randomUUID(), BusinessVerificationStatus.VERIFIED, "Checked source"));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals(BusinessVerificationStatus.UNVERIFIED, lead.getVerificationStatus());
    }

    @Test
    void recordsVerifierAndTimestampForSourcedBusiness() {
        UUID userId = UUID.randomUUID();
        lead.setSourceUrl("https://example.com/business");
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));
        when(leads.save(any(Lead.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.setVerification(
                organizationId, leadId, userId, BusinessVerificationStatus.VERIFIED, "Confirmed against source");

        assertEquals(BusinessVerificationStatus.VERIFIED, result.verificationStatus());
        assertEquals(userId, result.verifiedBy());
        assertNotNull(result.verifiedAt());
    }

    @Test
    void changingContactAddressRequiresConsentToBeConfirmedAgain() {
        lead.setEmail("old@example.com");
        lead.setEmailOptIn(true);
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));

        ApiException error = assertThrows(ApiException.class, () -> service.update(organizationId, leadId,
                new LeadRequest("Asha Rao", null, "new@example.com", null, null, null,
                        true, false, null, null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals("old@example.com", lead.getEmail());
        assertEquals(true, lead.isEmailOptIn());
    }
}
