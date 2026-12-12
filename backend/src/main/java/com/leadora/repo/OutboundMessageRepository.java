package com.leadora.repo;

import com.leadora.domain.OutboundMessage;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboundMessageRepository extends JpaRepository<OutboundMessage, UUID> {
    List<OutboundMessage> findTop50ByOrganizationIdAndLeadIdOrderByCreatedAtDesc(UUID organizationId, UUID leadId);
}
