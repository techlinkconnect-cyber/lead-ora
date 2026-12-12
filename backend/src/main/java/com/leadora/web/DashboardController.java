package com.leadora.web;

import com.leadora.security.AuthUser;
import com.leadora.service.DashboardService;
import com.leadora.web.Dtos.DashboardDto;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) { this.service = service; }

    @GetMapping
    public DashboardDto summary(@AuthenticationPrincipal AuthUser u) {
        return service.summary(u.organizationId(), u.userId());
    }
}
