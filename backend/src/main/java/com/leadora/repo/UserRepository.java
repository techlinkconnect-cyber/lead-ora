package com.leadora.repo;

import com.leadora.domain.User;
import com.leadora.domain.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
    long countByOrganizationIdAndRole(UUID organizationId, Role role);
    List<User> findByOrganizationIdOrderByCreatedAtAsc(UUID organizationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.organizationId = :organizationId")
    List<User> lockByOrganizationId(@Param("organizationId") UUID organizationId);
}
