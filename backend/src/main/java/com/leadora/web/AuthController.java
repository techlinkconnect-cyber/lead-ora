package com.leadora.web;

import com.leadora.security.AuthUser;
import com.leadora.service.AuthService;
import com.leadora.web.Dtos.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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

    @GetMapping("/auth/region-currency")
    public Map<String, String> regionCurrency(@RequestParam String region) {
        return Map.of("currency", auth.currencyForRegion(region));
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }

    @PostMapping("/auth/password-reset/request")
    public Map<String, String> requestPasswordReset(@Valid @RequestBody PasswordResetRequest r) {
        auth.requestPasswordReset(r.email());
        return Map.of("message", "If the account exists, a password reset link will be sent.");
    }

    @PostMapping("/auth/password-reset/confirm")
    public Map<String, String> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequest r) {
        auth.confirmPasswordReset(r.token(), r.password());
        return Map.of("message", "Password updated. You can now sign in.");
    }

    @GetMapping("/auth/me")
    public AuthResponse me(@AuthenticationPrincipal AuthUser u) { return auth.me(u.userId()); }

    @GetMapping("/users")
    public List<UserDto> team(@AuthenticationPrincipal AuthUser u) { return auth.team(u.organizationId()); }

    @PatchMapping("/organization")
    @PreAuthorize("hasRole('ADMIN')")
    public OrganizationDto updateOrganization(@AuthenticationPrincipal AuthUser u,
                                              @Valid @RequestBody UpdateOrganizationRequest r) {
        return auth.updateOrganization(u.organizationId(), r);
    }

    @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto addMember(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody CreateUserRequest r) {
        return auth.addMember(u.organizationId(), r);
    }

    @PatchMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto updateMember(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id,
                                @Valid @RequestBody UpdateUserRequest r) {
        return auth.updateMember(u.organizationId(), u.userId(), id, r);
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMember(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) {
        auth.deleteMember(u.organizationId(), u.userId(), id);
    }

    @PatchMapping("/auth/preferences")
    public UserDto updatePreferences(@AuthenticationPrincipal AuthUser u,
                                     @Valid @RequestBody UserPreferencesRequest r) {
        return auth.updatePreferences(u.userId(), r);
    }
}
