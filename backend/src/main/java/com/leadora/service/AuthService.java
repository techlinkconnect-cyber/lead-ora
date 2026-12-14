package com.leadora.service;

import com.leadora.domain.Organization;
import com.leadora.domain.PasswordResetToken;
import com.leadora.domain.Role;
import com.leadora.domain.User;
import com.leadora.repo.OrganizationRepository;
import com.leadora.repo.PasswordResetTokenRepository;
import com.leadora.repo.UserRepository;
import com.leadora.security.JwtService;
import com.leadora.security.PlatformAdminAccess;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.Currency;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final OrganizationRepository orgs;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final PasswordResetTokenRepository resetTokens;
    private final EmailDeliveryService emailDelivery;
    private final String appUrl;
    private final PlatformAdminAccess platformAdminAccess;
    private final ApplicationEventPublisher events;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserRepository users, OrganizationRepository orgs, PasswordEncoder encoder, JwtService jwt,
                       PasswordResetTokenRepository resetTokens, EmailDeliveryService emailDelivery,
                       @Value("${leadora.app-url:http://localhost:5173}") String appUrl,
                       PlatformAdminAccess platformAdminAccess, ApplicationEventPublisher events) {
        this.users = users;
        this.orgs = orgs;
        this.encoder = encoder;
        this.jwt = jwt;
        this.resetTokens = resetTokens;
        this.emailDelivery = emailDelivery;
        this.appUrl = appUrl.replaceAll("/+$", "");
        this.platformAdminAccess = platformAdminAccess;
        this.events = events;
    }

    @Transactional
    public AuthResponse register(RegisterRequest r) {
        if (users.existsByEmailIgnoreCase(r.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Organization org = new Organization();
        org.setName(r.organizationName().trim());
        org = orgs.save(org);
        if ((r.currency() == null) != (r.timeZone() == null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide both currency and time zone");
        }
        UserPreferencesRequest preferences = r.currency() == null ? null : new UserPreferencesRequest(r.currency(), r.timeZone());
        User u = newUser(org.getId(), r.name(), r.email(), r.password(), Role.ADMIN, preferences);
        events.publishEvent(new CompanyRegisteredEvent(org.getId(), org.getName(), u.getName(), u.getEmail()));
        return new AuthResponse(jwt.generate(u), UserDto.from(u), org.getName(), platformAdminAccess.isPlatformAdmin(u));
    }

    public String currencyForRegion(String region) {
        if (!region.matches("[A-Za-z]{2}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Region must be a two-letter country code");
        }
        try {
            Currency currency = Currency.getInstance(new Locale.Builder().setRegion(region).build());
            if (currency != null) return currency.getCurrencyCode();
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No currency is available for this region");
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "No currency is available for this region");
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect email or password"));
        return new AuthResponse(jwt.generate(u), UserDto.from(u), orgName(u.getOrganizationId()), platformAdminAccess.isPlatformAdmin(u));
    }

    @Transactional(readOnly = true)
    public AuthResponse me(UUID userId) {
        User u = users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session expired"));
        return new AuthResponse(null, UserDto.from(u), orgName(u.getOrganizationId()), platformAdminAccess.isPlatformAdmin(u));
    }

    @Transactional(readOnly = true)
    public List<UserDto> team(UUID orgId) {
        return users.findByOrganizationIdOrderByCreatedAtAsc(orgId).stream().map(UserDto::from).toList();
    }

    @Transactional
    public OrganizationDto updateOrganization(UUID orgId, UpdateOrganizationRequest request) {
        Organization org = orgs.findById(orgId).orElseThrow(() -> ApiException.notFound("Organization"));
        org.setName(request.name().trim());
        return new OrganizationDto(orgs.save(org).getName());
    }

    @Transactional
    public UserDto addMember(UUID orgId, CreateUserRequest r) {
        if (users.existsByEmailIgnoreCase(r.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Role role = "ADMIN".equalsIgnoreCase(r.role()) ? Role.ADMIN : Role.MEMBER;
        return UserDto.from(newUser(orgId, r.name(), r.email(), r.password(), role, null));
    }

    @Transactional
    public UserDto updateMember(UUID orgId, UUID actorId, UUID memberId, UpdateUserRequest r) {
        List<User> organizationUsers = users.lockByOrganizationId(orgId);
        User member = organizationUsers.stream().filter(u -> u.getId().equals(memberId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Team member"));
        Role role = parseRole(r.role());
        if (memberId.equals(actorId) && role != member.getRole()) {
            throw new ApiException(HttpStatus.CONFLICT, "You cannot change your own role");
        }
        if (!member.getEmail().equalsIgnoreCase(r.email())
                && users.existsByEmailIgnoreCaseAndIdNot(r.email(), memberId)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        if (member.getRole() == Role.ADMIN && role != Role.ADMIN
                && organizationUsers.stream().filter(u -> u.getRole() == Role.ADMIN).count() <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "The organization must have at least one admin");
        }
        member.setName(r.name().trim());
        member.setEmail(r.email().trim().toLowerCase(Locale.ROOT));
        member.setRole(role);
        return UserDto.from(users.save(member));
    }

    @Transactional
    public void deleteMember(UUID orgId, UUID actorId, UUID memberId) {
        if (memberId.equals(actorId)) {
            throw new ApiException(HttpStatus.CONFLICT, "You cannot delete your own account");
        }
        List<User> organizationUsers = users.lockByOrganizationId(orgId);
        User member = organizationUsers.stream().filter(u -> u.getId().equals(memberId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Team member"));
        if (member.getRole() == Role.ADMIN
                && organizationUsers.stream().filter(u -> u.getRole() == Role.ADMIN).count() <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "The organization must have at least one admin");
        }
        users.delete(member);
    }

    @Transactional
    public UserDto updatePreferences(UUID userId, UserPreferencesRequest request) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session expired"));
        applyPreferences(user, request);
        return UserDto.from(users.save(user));
    }

    private void applyPreferences(User user, UserPreferencesRequest request) {
        String currencyCode = request.currency().trim().toUpperCase(Locale.ROOT);
        try {
            Currency.getInstance(currencyCode);
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Currency must be a supported ISO 4217 code");
        }
        String timeZone = request.timeZone().trim();
        try {
            ZoneId.of(timeZone);
        } catch (DateTimeException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Time zone must be a valid IANA time zone");
        }
        user.setCurrency(currencyCode);
        user.setTimeZone(timeZone);
    }

    @Transactional
    public void requestPasswordReset(String email) {
        if (!emailDelivery.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Password reset email is not configured");
        }
        users.findByEmailIgnoreCase(email.trim()).ifPresent(user -> {
            String rawToken = createToken();
            for (PasswordResetToken old : resetTokens.findAllByUserIdAndUsedAtIsNull(user.getId())) {
                old.setUsedAt(Instant.now());
                resetTokens.save(old);
            }
            PasswordResetToken token = new PasswordResetToken();
            token.setId(UUID.randomUUID());
            token.setUserId(user.getId());
            token.setTokenHash(hashToken(rawToken));
            token.setExpiresAt(Instant.now().plusSeconds(1800));
            resetTokens.save(token);
            String link = appUrl + "/reset-password?token=" + rawToken;
            try {
                emailDelivery.send(user.getEmail(), "Reset your LeadOra password",
                        "A password reset was requested for your LeadOra account.\n\n"
                                + "Use this link within 30 minutes to choose a new password:\n"
                                + link + "\n\nIf you did not request this, you can ignore this email.");
            } catch (MessagingProviderException | MailException e) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Password reset email could not be sent");
            }
        });
    }

    @Transactional
    public void confirmPasswordReset(String rawToken, String newPassword) {
        PasswordResetToken token = resetTokens
                .findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(hashToken(rawToken), Instant.now())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired reset link"));
        User user = users.findById(token.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired reset link"));
        user.setPasswordHash(encoder.encode(newPassword));
        user.setAuthVersion(user.getAuthVersion() + 1);
        users.save(user);
        token.setUsedAt(Instant.now());
        resetTokens.save(token);
    }

    private User newUser(UUID orgId, String name, String email, String password, Role role, UserPreferencesRequest preferences) {
        User u = new User();
        u.setOrganizationId(orgId);
        u.setName(name.trim());
        u.setEmail(email.trim().toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        if (preferences != null) applyPreferences(u, preferences);
        return users.save(u);
    }

    private Role parseRole(String role) {
        try {
            return Role.valueOf(role.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Role must be ADMIN or MEMBER");
        }
    }

    private String createToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private String orgName(UUID orgId) {
        return orgs.findById(orgId).map(Organization::getName).orElse("");
    }
}
