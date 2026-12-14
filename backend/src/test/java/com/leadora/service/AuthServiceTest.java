package com.leadora.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.leadora.domain.PasswordResetToken;
import com.leadora.domain.Organization;
import com.leadora.domain.Role;
import com.leadora.domain.User;
import com.leadora.repo.OrganizationRepository;
import com.leadora.repo.PasswordResetTokenRepository;
import com.leadora.repo.UserRepository;
import com.leadora.security.JwtService;
import com.leadora.security.PlatformAdminAccess;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.RegisterRequest;
import com.leadora.web.Dtos.UpdateOrganizationRequest;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock private UserRepository users;
    @Mock private OrganizationRepository organizations;
    private final org.springframework.security.crypto.password.PasswordEncoder encoder =
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
    private final JwtService jwt = new JwtService("test-secret-that-is-at-least-thirty-two-characters", 720);
    @Mock private PasswordResetTokenRepository resetTokens;
    @Mock private ApplicationEventPublisher events;
    private RecordingEmailDeliveryService emailDelivery;

    private AuthService service;

    @BeforeEach
    void setUp() {
        emailDelivery = new RecordingEmailDeliveryService();
        service = new AuthService(users, organizations, encoder, jwt, resetTokens, emailDelivery,
                "https://app.example.test", new PlatformAdminAccess(""), events);
    }

    @Test
    void passwordResetEmailsSingleUseRandomTokenAndStoresOnlyItsHash() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setEmail("owner@example.test");
        emailDelivery.configured = true;
        when(users.findByEmailIgnoreCase("owner@example.test")).thenReturn(Optional.of(user));
        when(resetTokens.findAllByUserIdAndUsedAtIsNull(userId)).thenReturn(List.of());
        when(resetTokens.save(any())).thenAnswer(call -> call.getArgument(0));

        service.requestPasswordReset("owner@example.test");

        var token = org.mockito.ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(resetTokens).save(token.capture());
        String link = emailDelivery.body.lines().filter(line -> line.contains("/reset-password?token="))
                .findFirst().orElseThrow();
        String rawToken = link.substring(link.indexOf("?token=") + "?token=".length());

        assertEquals(43, rawToken.length());
        assertEquals("owner@example.test", emailDelivery.recipient);
        assertEquals("Reset your LeadOra password", emailDelivery.subject);
        assertNotEquals(rawToken, token.getValue().getTokenHash());
        assertEquals(64, token.getValue().getTokenHash().length());
        assertEquals(1800, token.getValue().getExpiresAt().getEpochSecond() - token.getValue().getCreatedAt().getEpochSecond(), 2);
    }

    @Test
    void refusesToDeleteTheOnlyOrganizationAdmin() {
        UUID orgId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID otherAdminId = UUID.randomUUID();
        User actor = new User();
        actor.setId(actorId);
        actor.setRole(Role.MEMBER);
        User onlyAdmin = new User();
        onlyAdmin.setId(otherAdminId);
        onlyAdmin.setRole(Role.ADMIN);
        when(users.lockByOrganizationId(orgId)).thenReturn(List.of(actor, onlyAdmin));

        assertThrows(ApiException.class, () -> service.deleteMember(orgId, actorId, otherAdminId));

        verify(users, never()).delete(any(User.class));
    }

    @Test
    void rejectsExpiredOrAlreadyUsedResetTokens() {
        when(resetTokens.findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(any(), any()))
                .thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.confirmPasswordReset("invalid-token", "new-password"));

        verify(users, never()).save(any(User.class));
    }

    @Test
    void registrationCreatesASeparateOrganizationForEachCompany() {
        when(organizations.save(any(Organization.class))).thenAnswer(call -> {
            Organization organization = call.getArgument(0);
            organization.setId(UUID.randomUUID());
            return organization;
        });
        when(users.save(any(User.class))).thenAnswer(call -> {
            User user = call.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });

        var first = service.register(new RegisterRequest("First company", "First", "first@example.test", "password1", null, null));
        var second = service.register(new RegisterRequest("Second company", "Second", "second@example.test", "password2", null, null));

        assertEquals("First company", first.organizationName());
        assertEquals("Second company", second.organizationName());
        assertEquals("USD", first.user().currency());
        assertEquals("America/New_York", first.user().timeZone());
        assertNotEquals(jwt.parse(first.token()).organizationId(), jwt.parse(second.token()).organizationId());
        verify(events).publishEvent(new CompanyRegisteredEvent(jwt.parse(first.token()).organizationId(),
                "First company", "First", "first@example.test"));
    }

    @Test
    void updatesOnlyTheRequestedOrganizationAndTrimsItsName() {
        UUID orgId = UUID.randomUUID();
        Organization organization = new Organization();
        organization.setId(orgId);
        organization.setName("Old name");
        when(organizations.findById(orgId)).thenReturn(Optional.of(organization));
        when(organizations.save(organization)).thenReturn(organization);

        var result = service.updateOrganization(orgId, new UpdateOrganizationRequest("  New name  "));

        assertEquals("New name", result.name());
        assertEquals("New name", organization.getName());
        verify(organizations).save(organization);
    }

    @Test
    void rejectsUpdateWhenOrganizationDoesNotExist() {
        UUID orgId = UUID.randomUUID();
        when(organizations.findById(orgId)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.updateOrganization(orgId, new UpdateOrganizationRequest("Name")));
        verify(organizations, never()).save(any(Organization.class));
    }

    @Test
    void suggestsCurrencyFromBrowserRegion() {
        assertEquals("INR", service.currencyForRegion("IN"));
        assertEquals("USD", service.currencyForRegion("us"));
        assertEquals("EUR", service.currencyForRegion("DE"));
        assertThrows(ApiException.class, () -> service.currencyForRegion("ZZ"));
        assertThrows(ApiException.class, () -> service.currencyForRegion("invalid"));
    }

    @Test
    void registrationSavesSelectedRegionalPreferences() {
        when(organizations.save(any(Organization.class))).thenAnswer(call -> {
            Organization organization = call.getArgument(0);
            organization.setId(UUID.randomUUID());
            return organization;
        });
        when(users.save(any(User.class))).thenAnswer(call -> {
            User user = call.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });

        var result = service.register(new RegisterRequest(
                "Company", "Owner", "owner@example.test", "password1", "inr", "Asia/Kolkata"));

        assertEquals("INR", result.user().currency());
        assertEquals("Asia/Kolkata", result.user().timeZone());
    }

    @Test
    void registrationRejectsIncompleteOrInvalidPreferences() {
        when(organizations.save(any(Organization.class))).thenAnswer(call -> call.getArgument(0));

        assertThrows(ApiException.class, () -> service.register(new RegisterRequest(
                "Company", "Owner", "owner@example.test", "password1", "INR", null)));
        assertThrows(ApiException.class, () -> service.register(new RegisterRequest(
                "Company", "Owner", "owner@example.test", "password1", "XYZ", "Asia/Kolkata")));
        assertThrows(ApiException.class, () -> service.register(new RegisterRequest(
                "Company", "Owner", "owner@example.test", "password1", "INR", "Not/AZone")));
        verify(users, never()).save(any(User.class));
    }

    private static class RecordingEmailDeliveryService extends EmailDeliveryService {
        private boolean configured;
        private String recipient;
        private String subject;
        private String body;

        RecordingEmailDeliveryService() {
            super(new MockEnvironment());
        }

        @Override
        public boolean isConfigured() {
            return configured;
        }

        @Override
        public void send(String recipient, String subject, String body) {
            this.recipient = recipient;
            this.subject = subject;
            this.body = body;
        }
    }
}
