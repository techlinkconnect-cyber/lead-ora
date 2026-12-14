package com.leadora.web;

import com.leadora.security.AuthUser;
import com.leadora.service.AuthService;
import com.leadora.service.EmailDeliveryService;
import com.leadora.service.MessagingProviderException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/support")
public class SupportController {
    private final AuthService auth;
    private final EmailDeliveryService email;

    public SupportController(AuthService auth, EmailDeliveryService email) {
        this.auth = auth;
        this.email = email;
    }

    public record SupportRequest(@NotBlank @Size(max = 150) @Pattern(regexp = "[^\\r\\n]*") String subject,
                                 @NotBlank @Size(max = 3000) String message) {}

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(@AuthenticationPrincipal AuthUser principal, @Valid @RequestBody SupportRequest request) {
        var account = auth.me(principal.userId());
        String body = "Company: " + account.organizationName() + "\n"
                + "Name: " + account.user().name() + "\n"
                + "Email: " + account.user().email() + "\n\n"
                + request.message().trim();
        try {
            email.send("techlink.connect@gmail.com", "[LeadOra support] " + request.subject().trim(), body);
        } catch (MessagingProviderException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Could not send your request. Please try again later.");
        }
    }
}
