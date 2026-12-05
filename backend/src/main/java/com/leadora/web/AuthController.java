package com.leadora.web;

import com.leadora.security.AuthUser;
import com.leadora.service.AuthService;
import com.leadora.web.Dtos.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/auth/register") @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) { return auth.register(r); }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }

    @GetMapping("/auth/me")
    public AuthResponse me(@AuthenticationPrincipal AuthUser u) { return auth.me(u.userId()); }

    @GetMapping("/users")
    public List<UserDto> team(@AuthenticationPrincipal AuthUser u) { return auth.team(u.organizationId()); }

    @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto addMember(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody CreateUserRequest r) {
        return auth.addMember(u.organizationId(), r);
    }
}
