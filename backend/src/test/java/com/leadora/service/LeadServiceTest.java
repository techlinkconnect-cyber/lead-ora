package com.leadora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.leadora.domain.BusinessVerificationStatus;
import com.leadora.domain.Lead;
import com.leadora.repo.LeadRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.LeadRequest;
import java.util.Optional;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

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
    void cannotAccessAnotherCompanysLead() {
        UUID otherOrganization = UUID.randomUUID();
        when(leads.findByIdAndOrganizationId(leadId, otherOrganization)).thenReturn(Optional.empty());

        ApiException error = assertThrows(ApiException.class, () -> service.get(otherOrganization, leadId));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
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

    @Test
    void searchUsesStableOrderingForPagination() {
        when(leads.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> Page.empty(invocation.getArgument(1)));

        service.search(organizationId, "Asha", null, null, 2, 25);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(leads).findAll(any(Specification.class), pageable.capture());
        assertEquals(2, pageable.getValue().getPageNumber());
        assertEquals(25, pageable.getValue().getPageSize());
        assertEquals(Sort.by(Sort.Direction.DESC, "createdAt", "id"), pageable.getValue().getSort());
    }

    @Test
    void acceptsWwwSourceAndKeepsExplicitHttpUrls() {
        when(leads.save(any(Lead.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals("https://www.example.com/profile?x=1",
                service.create(organizationId, requestWithSource("  www.example.com/profile?x=1  ")).sourceUrl());
        assertEquals("https://WWW.example.com/profile",
                service.create(organizationId, requestWithSource("WWW.example.com/profile")).sourceUrl());
        assertEquals("http://example.com/profile",
                service.create(organizationId, requestWithSource("http://example.com/profile")).sourceUrl());
    }

    @Test
    void equivalentWwwSourceDoesNotResetVerification() {
        lead.setSourceUrl("https://www.example.com/profile");
        lead.setVerificationStatus(BusinessVerificationStatus.VERIFIED);
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.of(lead));
        when(leads.save(any(Lead.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(organizationId, leadId, requestWithSource("www.example.com/profile"));

        assertEquals(BusinessVerificationStatus.VERIFIED, result.verificationStatus());
    }

    @Test
    void rejectsMalformedOrUnsupportedSourceUrls() {
        for (String value : new String[] { "www..example.com", "ftp://example.com", "javascript:alert(1)" }) {
            ApiException error = assertThrows(ApiException.class,
                    () -> service.create(organizationId, requestWithSource(value)));
            assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        }
    }

    @Test
    void normalizesWwwSourceDuringCsvImport() {
        var file = new MockMultipartFile("file", "leads.csv", "text/csv",
                "name,source_url\nExample,www.example.com/profile\n".getBytes(StandardCharsets.UTF_8));

        var result = service.importCsv(organizationId, file);

        assertEquals(1, result.imported());
        verify(leads).saveAll(argThat(items -> {
            var iterator = items.iterator();
            return iterator.hasNext() && "https://www.example.com/profile".equals(iterator.next().getSourceUrl())
                    && !iterator.hasNext();
        }));
    }

    private static LeadRequest requestWithSource(String sourceUrl) {
        return new LeadRequest("Asha Rao", null, null, null, null, sourceUrl,
                null, null, null, null, null);
    }
}
