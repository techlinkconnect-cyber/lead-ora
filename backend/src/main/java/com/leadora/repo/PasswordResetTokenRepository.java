package com.leadora.repo;

import com.leadora.domain.PasswordResetToken;
import java.time.Instant;
import java.util.Optional;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {
    Optional<PasswordResetToken> findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(String tokenHash, Instant now);
    List<PasswordResetToken> findAllByUserIdAndUsedAtIsNull(UUID userId);
}
