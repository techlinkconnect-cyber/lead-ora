package com.leadora.web;

import com.leadora.security.AuthUser;
import com.leadora.service.NotificationService;
import com.leadora.web.Dtos.NotificationDto;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public List<NotificationDto> list(@AuthenticationPrincipal AuthUser user) {
        return notifications.list(user.organizationId(), user.userId());
    }

    @PatchMapping("/{id}/read")
    public NotificationDto markRead(@AuthenticationPrincipal AuthUser user, @PathVariable UUID id) {
        return notifications.markRead(user.organizationId(), user.userId(), id);
    }
}
