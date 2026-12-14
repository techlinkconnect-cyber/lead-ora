package com.leadora.web;

import com.leadora.domain.Role;
import com.leadora.repo.UserRepository;
import com.leadora.security.AuthUser;
import com.leadora.security.PlatformAdminAccess;
import com.leadora.web.Dtos.PageDto;
import com.leadora.web.Dtos.PlatformAdminDto;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/platform")
public class PlatformAdminController {
    private final UserRepository users;
    private final PlatformAdminAccess access;

    public PlatformAdminController(UserRepository users, PlatformAdminAccess access) {
        this.users = users;
        this.access = access;
    }

    @GetMapping("/admins")
    @Transactional(readOnly = true)
    public PageDto<PlatformAdminDto> admins(@AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        access.requirePlatformAdmin(user);
        var result = users.findAdminDetails(Role.ADMIN, PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size))));
        var items = result.getContent().stream()
                .map(a -> new PlatformAdminDto(a.getName(), a.getEmail(), a.getCompany(), a.getRole().name())).toList();
        return new PageDto<>(items, result.getTotalElements(), result.getNumber(), result.getSize());
    }
}
