package com.leadora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.leadora.domain.FollowUp;
import com.leadora.repo.FollowUpRepository;
import com.leadora.repo.LeadRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.FollowUpRequest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FollowUpServiceTest {
    @Mock private FollowUpRepository followUps;
    @Mock private LeadRepository leads;

    @Test
    void followUpLeadNamesAreResolvedOnlyWithinTheCompany() {
        UUID organizationId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        FollowUp followUp = new FollowUp();
        followUp.setOrganizationId(organizationId);
        followUp.setLeadId(leadId);
        when(followUps.findByOrganizationIdAndCompletedFalseOrderByDueAtAsc(organizationId))
                .thenReturn(List.of(followUp));
        when(leads.findByOrganizationIdAndIdIn(organizationId, List.of(leadId)))
                .thenReturn(List.of());

        var result = new FollowUpService(followUps, leads).list(organizationId, "pending");

        assertEquals("Deleted lead", result.get(0).leadName());
        verify(leads).findByOrganizationIdAndIdIn(organizationId, List.of(leadId));
    }

    @Test
    void cannotCreateFollowUpForAnotherCompanysLead() {
        UUID organizationId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        when(leads.findByIdAndOrganizationId(leadId, organizationId)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> new FollowUpService(followUps, leads).create(
                organizationId, new FollowUpRequest(leadId, "Call", Instant.now())));
    }
}
