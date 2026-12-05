package com.leadora.repo;

import com.leadora.domain.FollowUp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FollowUpRepository extends JpaRepository<FollowUp, UUID> {
    Optional<FollowUp> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<FollowUp> findByOrganizationIdAndCompletedFalseOrderByDueAtAsc(UUID org);
    List<FollowUp> findByOrganizationIdAndCompletedFalseAndDueAtBeforeOrderByDueAtAsc(UUID org, Instant before);
    List<FollowUp> findTop100ByOrganizationIdAndCompletedTrueOrderByCompletedAtDesc(UUID org);
    List<FollowUp> findByOrganizationIdAndLeadIdOrderByDueAtAsc(UUID org, UUID leadId);
    long countByOrganizationIdAndCompletedFalse(UUID org);
    long countByOrganizationIdAndCompletedFalseAndDueAtBefore(UUID org, Instant before);
    long countByOrganizationIdAndCompletedFalseAndDueAtBetween(UUID org, Instant from, Instant to);
}
