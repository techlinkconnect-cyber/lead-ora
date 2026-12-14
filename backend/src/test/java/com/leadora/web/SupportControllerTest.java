package com.leadora.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.leadora.security.AuthUser;
import com.leadora.service.AuthService;
import com.leadora.service.EmailDeliveryService;
import com.leadora.service.MessagingProviderException;
import com.leadora.web.Dtos.AuthResponse;
import com.leadora.web.Dtos.UserDto;
import com.leadora.web.SupportController.SupportRequest;
import jakarta.validation.Validation;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class SupportControllerTest {
    @Mock private AuthService auth;
    @Mock private EmailDeliveryService email;
    private final UUID userId = UUID.randomUUID();
    private final AuthUser principal = new AuthUser(userId, UUID.randomUUID(), "MEMBER", 0);
    private SupportController controller;

    @BeforeEach
    void setUp() {
        controller = new SupportController(auth, email);
    }

    private void stubAccount() {
        when(auth.me(userId)).thenReturn(new AuthResponse(null,
                new UserDto(userId, "Alex", "alex@example.test", "MEMBER", "USD", "America/New_York"),
                "Example company", false));
    }

    @Test
    void sendsIssueToSupportWithAccountDetails() {
        stubAccount();
        controller.send(principal, new SupportRequest("Login problem", "Cannot sign in"));

        verify(email).send("techlink.connect@gmail.com", "[LeadOra support] Login problem",
                "Company: Example company\nName: Alex\nEmail: alex@example.test\n\nCannot sign in");
    }

    @Test
    void reportsDeliveryFailureInsteadOfSuccess() {
        stubAccount();
        doThrow(new MessagingProviderException("EMAIL_AUTHENTICATION_FAILED"))
                .when(email).send(anyString(), anyString(), anyString());

        ApiException error = assertThrows(ApiException.class,
                () -> controller.send(principal, new SupportRequest("Problem", "Details")));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatus());
    }

    @Test
    void rejectsNewlinesInSubject() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertFalse(factory.getValidator().validate(new SupportRequest("Problem\nOther", "Details")).isEmpty());
        }
    }
}
