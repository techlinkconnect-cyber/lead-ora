package com.leadora.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "outbound_messages")
@Getter
@Setter
public class OutboundMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    @Column(name = "lead_id", nullable = false)
    private UUID leadId;
    @Column(name = "actor_user_id")
    private UUID actorUserId;
    @Column(nullable = false)
    private String channel;
    @Column(nullable = false)
    private String status;
    @Column(name = "provider_message_id")
    private String providerMessageId;
    @Column(name = "error_code")
    private String errorCode;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
