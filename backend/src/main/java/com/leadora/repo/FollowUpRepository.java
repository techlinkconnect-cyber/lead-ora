package com.leadora.repo;

import com.leadora.domain.FollowUp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FollowUpRepository extends JpaRepository<FollowUp, UUID> {
    Optional<FollowUp> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<FollowUp> findByOrganizationIdAndCompletedFalseOrderByDueAtAsc(UUID org);
    List<FollowUp> findByOrganizationIdAndCompletedFalseAndDueAtBeforeOrderByDueAtAsc(UUID org, Instant before);
    List<FollowUp> findTop100ByOrganizationIdAndCompletedTrueOrderByCompletedAtDesc(UUID org);
    List<FollowUp> findByOrganizationIdAndLeadIdOrderByDueAtAsc(UUID org, UUID leadId);
    long countByOrganizationIdAndCompletedFalse(UUID org);
    long countByOrganizationIdAndCompletedFalseAndDueAtBefore(UUID org, Instant before);
    long countByOrganizationIdAndCompletedFalseAndDueAtGreaterThanEqualAndDueAtBefore(UUID org, Instant from, Instant to);
    List<FollowUp> findTop100ByCompletedFalseAndReminderDispatchedAtIsNullAndDueAtBeforeOrderByDueAtAsc(Instant now);

    @Modifying
    @Query("update FollowUp f set f.reminderDispatchedAt = :now where f.id = :id and f.completed = false and f.reminderDispatchedAt is null")
    int claimReminder(@Param("id") UUID id, @Param("now") Instant now);
}
