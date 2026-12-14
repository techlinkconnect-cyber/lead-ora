package com.leadora.repo;

import com.leadora.domain.User;
import com.leadora.domain.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
    long countByOrganizationIdAndRole(UUID organizationId, Role role);
    List<User> findByOrganizationIdOrderByCreatedAtAsc(UUID organizationId);

    interface AdminDetails {
        String getName();
        String getEmail();
        String getCompany();
        Role getRole();
    }

    @Query(value = "select u.name as name, u.email as email, o.name as company, u.role as role "
            + "from User u join Organization o on u.organizationId = o.id where u.role = :role "
            + "order by u.createdAt desc, u.id desc",
            countQuery = "select count(u) from User u join Organization o on u.organizationId = o.id where u.role = :role")
    Page<AdminDetails> findAdminDetails(@Param("role") Role role, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.organizationId = :organizationId")
    List<User> lockByOrganizationId(@Param("organizationId") UUID organizationId);
}
