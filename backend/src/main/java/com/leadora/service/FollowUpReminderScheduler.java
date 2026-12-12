package com.leadora.service;

import com.leadora.domain.FollowUp;
import com.leadora.domain.InAppNotification;
import com.leadora.repo.FollowUpRepository;
import com.leadora.repo.InAppNotificationRepository;
import com.leadora.repo.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class FollowUpReminderScheduler {
    private final FollowUpRepository followUps;
    private final InAppNotificationRepository notifications;
    private final UserRepository users;

    public FollowUpReminderScheduler(FollowUpRepository followUps, InAppNotificationRepository notifications, UserRepository users) {
        this.followUps = followUps;
        this.notifications = notifications;
        this.users = users;
    }

    @Scheduled(fixedDelayString = "${leadora.reminders.poll-interval-ms:60000}")
    @Transactional
    public void dispatchDueReminders() {
        Instant now = Instant.now();
        List<FollowUp> due = followUps.findTop100ByCompletedFalseAndReminderDispatchedAtIsNullAndDueAtBeforeOrderByDueAtAsc(now);
        for (FollowUp followUp : due) {
            if (followUps.claimReminder(followUp.getId(), now) != 1) continue;

            List<InAppNotification> pending = new ArrayList<>();
            users.findByOrganizationIdOrderByCreatedAtAsc(followUp.getOrganizationId()).forEach(user -> {
                InAppNotification notification = new InAppNotification();
                notification.setOrganizationId(followUp.getOrganizationId());
                notification.setUserId(user.getId());
                notification.setFollowUpId(followUp.getId());
                String title = "Follow-up due: " + followUp.getTitle();
                notification.setTitle(title.length() > 300 ? title.substring(0, 300) : title);
                pending.add(notification);
            });
            notifications.saveAll(pending);
        }
    }
}
