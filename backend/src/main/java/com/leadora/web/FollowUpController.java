package com.leadora.web;

import com.leadora.security.AuthUser;
import com.leadora.service.FollowUpService;
import com.leadora.web.Dtos.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/follow-ups")
public class FollowUpController {
    private final FollowUpService service;

    public FollowUpController(FollowUpService service) { this.service = service; }

    @GetMapping
    public List<FollowUpDto> list(@AuthenticationPrincipal AuthUser u, @RequestParam(defaultValue = "pending") String filter) {
        return service.list(u.organizationId(), filter);
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public FollowUpDto create(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody FollowUpRequest r) {
        return service.create(u.organizationId(), r);
    }

    @PatchMapping("/{id}/complete")
    public FollowUpDto complete(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) {
        return service.setCompleted(u.organizationId(), id, true);
    }

    @PatchMapping("/{id}/reopen")
    public FollowUpDto reopen(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) {
        return service.setCompleted(u.organizationId(), id, false);
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) { service.delete(u.organizationId(), id); }
}
