package com.leadora.service;

import com.leadora.domain.InAppNotification;
import com.leadora.repo.InAppNotificationRepository;
import com.leadora.web.ApiException;
import com.leadora.web.Dtos.NotificationDto;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final InAppNotificationRepository notifications;

    public NotificationService(InAppNotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> list(UUID organizationId, UUID userId) {
        return notifications.findTop100ByOrganizationIdAndUserIdOrderByCreatedAtDesc(organizationId, userId)
                .stream().map(NotificationDto::from).toList();
    }

    @Transactional
    public NotificationDto markRead(UUID organizationId, UUID userId, UUID id) {
        InAppNotification notification = notifications.findByIdAndOrganizationIdAndUserId(id, organizationId, userId)
                .orElseThrow(() -> ApiException.notFound("Notification"));
        if (notification.getReadAt() == null) notification.setReadAt(Instant.now());
        return NotificationDto.from(notification);
    }
}
