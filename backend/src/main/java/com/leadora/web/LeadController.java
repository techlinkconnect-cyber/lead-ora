package com.leadora.web;

import com.leadora.domain.LeadStatus;
import com.leadora.security.AuthUser;
import com.leadora.service.FollowUpService;
import com.leadora.service.LeadService;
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

    public LeadController(LeadService leads, FollowUpService followUps) { this.leads = leads; this.followUps = followUps; }

    @GetMapping
    public PageDto<LeadDto> search(@AuthenticationPrincipal AuthUser u,
                                   @RequestParam(required = false) String q,
                                   @RequestParam(required = false) LeadStatus status,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "25") int size) {
        return leads.search(u.organizationId(), q, status, page, size);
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

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) { leads.delete(u.organizationId(), id); }

    @GetMapping("/{id}/follow-ups")
    public List<FollowUpDto> followUps(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) {
        return followUps.forLead(u.organizationId(), id);
    }
}
