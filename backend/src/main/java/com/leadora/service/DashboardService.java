package com.leadora.service;

import com.leadora.domain.LeadStatus;
import com.leadora.domain.User;
import com.leadora.repo.FollowUpRepository;
import com.leadora.repo.LeadRepository;
import com.leadora.repo.UserRepository;
import com.leadora.web.Dtos.DashboardDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.leadora.web.ApiException;

@Service
public class DashboardService {
    private final LeadRepository leads;
    private final FollowUpRepository followUps;
    private final UserRepository users;

    public DashboardService(LeadRepository leads, FollowUpRepository followUps, UserRepository users) {
        this.leads = leads;
        this.followUps = followUps;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public DashboardDto summary(UUID org, UUID userId) {
        User user = users.findById(userId).filter(u -> u.getOrganizationId().equals(org))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session expired"));
        ZoneId zone = ZoneId.of(user.getTimeZone());
        long total = leads.countByOrganizationId(org);
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (LeadStatus s : LeadStatus.values()) byStatus.put(s.name(), leads.countByOrganizationIdAndStatus(org, s));

        long converted = byStatus.get(LeadStatus.CONVERTED.name());
        double rate = total == 0 ? 0 : Math.round(converted * 1000.0 / total) / 10.0;

        Instant now = Instant.now();
        LocalDate today = LocalDate.now(zone);
        Instant start = today.atStartOfDay(zone).toInstant();
        Instant end = today.plusDays(1).atStartOfDay(zone).toInstant();

        BigDecimal pipeline = leads.sumValue(org, List.of(LeadStatus.NEW, LeadStatus.CONTACTED, LeadStatus.QUALIFIED));
        BigDecimal won = leads.sumValue(org, List.of(LeadStatus.CONVERTED));

        return new DashboardDto(total, byStatus, rate,
                followUps.countByOrganizationIdAndCompletedFalse(org),
                followUps.countByOrganizationIdAndCompletedFalseAndDueAtBefore(org, now),
                followUps.countByOrganizationIdAndCompletedFalseAndDueAtGreaterThanEqualAndDueAtBefore(org, start, end),
                pipeline, won);
    }
}
