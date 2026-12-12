package com.leadora.web;

import com.leadora.domain.LeadStatus;
import com.leadora.domain.BusinessVerificationStatus;
import com.leadora.security.AuthUser;
import com.leadora.service.FollowUpService;
import com.leadora.service.LeadService;
import com.leadora.service.LeadScorer;
import com.leadora.web.Dtos.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/leads")
public class LeadController {
    private final LeadService leads;
    private final FollowUpService followUps;
    private final LeadScorer scorer;

    public LeadController(LeadService leads, FollowUpService followUps, LeadScorer scorer) {
        this.leads = leads;
        this.followUps = followUps;
        this.scorer = scorer;
    }

    @GetMapping
    public PageDto<LeadDto> search(@AuthenticationPrincipal AuthUser u,
                                   @RequestParam(required = false) String q,
                                   @RequestParam(required = false) LeadStatus status,
                                   @RequestParam(required = false) BusinessVerificationStatus verificationStatus,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "25") int size) {
        return leads.search(u.organizationId(), q, status, verificationStatus, page, size);
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public LeadDto create(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody LeadRequest r) {
        return leads.create(u.organizationId(), r);
    }

    @PostMapping("/import")
    public ImportResult importCsv(@AuthenticationPrincipal AuthUser u, @RequestParam("file") MultipartFile file) {
        return leads.importCsv(u.organizationId(), file);
    }

    @GetMapping("/{id}")
    public LeadDto get(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) { return leads.get(u.organizationId(), id); }

    @PutMapping("/{id}")
    public LeadDto update(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id, @Valid @RequestBody LeadRequest r) {
        return leads.update(u.organizationId(), id, r);
    }

    @PatchMapping("/{id}/status")
    public LeadDto status(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id, @Valid @RequestBody StatusRequest r) {
        return leads.updateStatus(u.organizationId(), id, r.status());
    }

    @PatchMapping("/{id}/verification")
    public LeadDto verify(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id, @Valid @RequestBody VerificationRequest r) {
        return leads.setVerification(u.organizationId(), id, u.userId(), r.status(), r.notes());
    }

    @GetMapping("/{id}/score")
    public LeadScoreDto score(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) {
        return scorer.score(leads.getForScoring(u.organizationId(), id));
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) { leads.delete(u.organizationId(), id); }

    @GetMapping("/{id}/follow-ups")
    public List<FollowUpDto> followUps(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) {
        return followUps.forLead(u.organizationId(), id);
    }
}
