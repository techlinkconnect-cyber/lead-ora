package com.leadora.repo;

import com.leadora.domain.InAppNotification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InAppNotificationRepository extends JpaRepository<InAppNotification, UUID> {
    List<InAppNotification> findTop100ByOrganizationIdAndUserIdOrderByCreatedAtDesc(UUID organizationId, UUID userId);
    Optional<InAppNotification> findByIdAndOrganizationIdAndUserId(UUID id, UUID organizationId, UUID userId);
}
