package com.leadora.repo;

import com.leadora.domain.Lead;
import com.leadora.domain.LeadStatus;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeadRepository extends JpaRepository<Lead, UUID>, JpaSpecificationExecutor<Lead> {
    Optional<Lead> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<Lead> findByOrganizationIdAndIdIn(UUID organizationId, Collection<UUID> ids);
    long countByOrganizationId(UUID organizationId);
    long countByOrganizationIdAndStatus(UUID organizationId, LeadStatus status);

    @Query("select coalesce(sum(l.value), 0) from Lead l where l.organizationId = :org and l.status in :statuses")
    BigDecimal sumValue(@Param("org") UUID org, @Param("statuses") Collection<LeadStatus> statuses);
}
