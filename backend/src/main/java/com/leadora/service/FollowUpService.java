package com.leadora.service;

import com.leadora.domain.FollowUp;
import com.leadora.domain.Lead;
import com.leadora.repo.FollowUpRepository;
import com.leadora.repo.LeadRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FollowUpService {
    private final FollowUpRepository repo;
    private final LeadRepository leads;

    public FollowUpService(FollowUpRepository repo, LeadRepository leads) { this.repo = repo; this.leads = leads; }

    /** filter: pending (default) | overdue | completed */
    @Transactional(readOnly = true)
    public List<FollowUpDto> list(UUID org, String filter) {
        List<FollowUp> items = switch (filter == null ? "pending" : filter) {
            case "overdue" -> repo.findByOrganizationIdAndCompletedFalseAndDueAtBeforeOrderByDueAtAsc(org, Instant.now());
            case "completed" -> repo.findTop100ByOrganizationIdAndCompletedTrueOrderByCompletedAtDesc(org);
            default -> repo.findByOrganizationIdAndCompletedFalseOrderByDueAtAsc(org);
        };
        return toDtos(org, items);
    }

    @Transactional(readOnly = true)
    public List<FollowUpDto> forLead(UUID org, UUID leadId) {
        return toDtos(org, repo.findByOrganizationIdAndLeadIdOrderByDueAtAsc(org, leadId));
    }

    @Transactional
    public FollowUpDto create(UUID org, FollowUpRequest r) {
        Lead lead = leads.findByIdAndOrganizationId(r.leadId(), org).orElseThrow(() -> ApiException.notFound("Lead"));
        FollowUp f = new FollowUp();
        f.setOrganizationId(org);
        f.setLeadId(lead.getId());
        f.setTitle(r.title().trim());
        f.setDueAt(r.dueAt());
        return FollowUpDto.from(repo.save(f), lead.getName());
    }

    @Transactional
    public FollowUpDto setCompleted(UUID org, UUID id, boolean completed) {
        FollowUp f = find(org, id);
        f.setCompleted(completed);
        f.setCompletedAt(completed ? Instant.now() : null);
        return toDtos(org, List.of(repo.save(f))).get(0);
    }

    @Transactional
    public void delete(UUID org, UUID id) { repo.delete(find(org, id)); }

    private FollowUp find(UUID org, UUID id) {
        return repo.findByIdAndOrganizationId(id, org).orElseThrow(() -> ApiException.notFound("Follow-up"));
    }

    private List<FollowUpDto> toDtos(UUID org, List<FollowUp> items) {
        if (items.isEmpty()) return List.of();
        Map<UUID, String> names = leads.findByOrganizationIdAndIdIn(org, items.stream().map(FollowUp::getLeadId).distinct().toList())
                .stream().collect(Collectors.toMap(Lead::getId, Lead::getName, (a, b) -> a));
        return items.stream().map(f -> FollowUpDto.from(f, names.getOrDefault(f.getLeadId(), "Deleted lead"))).toList();
    }
}
