package com.leadora.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "leads")
@Getter @Setter
public class Lead {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    @Column(nullable = false)
    private String name;
    private String company;
    private String email;
    private String phone;
    private String source;
    @Column(name = "source_url", length = 1000)
    private String sourceUrl;
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false)
    private BusinessVerificationStatus verificationStatus = BusinessVerificationStatus.UNVERIFIED;
    @Column(name = "verified_at")
    private Instant verifiedAt;
    @Column(name = "verified_by")
    private UUID verifiedBy;
    @Column(name = "verification_notes", columnDefinition = "text")
    private String verificationNotes;
    @Column(name = "email_opt_in", nullable = false)
    private boolean emailOptIn;
    @Column(name = "email_opt_in_at")
    private Instant emailOptInAt;
    @Column(name = "whatsapp_opt_in", nullable = false)
    private boolean whatsappOptIn;
    @Column(name = "whatsapp_opt_in_at")
    private Instant whatsappOptInAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeadStatus status = LeadStatus.NEW;
    @Column(name = "\"value\"")
    private BigDecimal value;
    @Column(columnDefinition = "text")
    private String notes;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void touch() { this.updatedAt = Instant.now(); }
}
