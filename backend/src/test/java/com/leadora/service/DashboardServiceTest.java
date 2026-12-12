package com.leadora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.leadora.domain.User;
import com.leadora.repo.FollowUpRepository;
import com.leadora.repo.LeadRepository;
import com.leadora.repo.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {
    @Mock private LeadRepository leads;
    @Mock private FollowUpRepository followUps;
    @Mock private UserRepository users;
    @InjectMocks private DashboardService service;

    @Test
    void calculatesDueTodayUsingTheUsersSelectedTimeZone() {
        UUID organizationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String timeZone = "America/Los_Angeles";
        User user = new User();
        user.setId(userId);
        user.setOrganizationId(organizationId);
        user.setTimeZone(timeZone);
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(leads.sumValue(eq(organizationId), any())).thenReturn(BigDecimal.ZERO);

        service.summary(organizationId, userId);

        ArgumentCaptor<Instant> start = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> end = ArgumentCaptor.forClass(Instant.class);
        verify(followUps).countByOrganizationIdAndCompletedFalseAndDueAtGreaterThanEqualAndDueAtBefore(
                eq(organizationId), start.capture(), end.capture());
        LocalDate today = LocalDate.now(ZoneId.of(timeZone));
        assertEquals(today.atStartOfDay(ZoneId.of(timeZone)).toInstant(), start.getValue());
        assertEquals(today.plusDays(1).atStartOfDay(ZoneId.of(timeZone)).toInstant(), end.getValue());
    }
}
