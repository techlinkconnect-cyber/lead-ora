package com.leadora.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "follow_ups")
@Getter @Setter
public class FollowUp {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    @Column(name = "lead_id", nullable = false)
    private UUID leadId;
    @Column(nullable = false)
    private String title;
    @Column(name = "due_at", nullable = false)
    private Instant dueAt;
    @Column(nullable = false)
    private boolean completed = false;
    @Column(name = "completed_at")
    private Instant completedAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "reminder_dispatched_at")
    private Instant reminderDispatchedAt;
}
