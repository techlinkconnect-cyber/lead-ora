package com.leadora.web;

import com.leadora.security.AuthUser;
import com.leadora.service.MessageService;
import com.leadora.web.Dtos.MessageDto;
import com.leadora.web.Dtos.MessageRequest;
import com.leadora.web.Dtos.MessagingConfigDto;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MessageController {
    private final MessageService messages;

    public MessageController(MessageService messages) {
        this.messages = messages;
    }

    @GetMapping("/messaging/config")
    public MessagingConfigDto configuration() {
        return messages.configuration();
    }

    @GetMapping("/leads/{leadId}/messages")
    public List<MessageDto> history(@AuthenticationPrincipal AuthUser user, @PathVariable UUID leadId) {
        return messages.history(user.organizationId(), leadId);
    }

    @PostMapping("/leads/{leadId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageDto send(@AuthenticationPrincipal AuthUser user, @PathVariable UUID leadId,
                           @Valid @RequestBody MessageRequest request) {
        return messages.send(user.organizationId(), user.userId(), leadId, request);
    }
}
