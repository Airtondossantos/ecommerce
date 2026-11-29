package com.ecommerce.platform.security;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from PasswordResetToken token where token.tokenHash = :tokenHash")
    Optional<PasswordResetToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("update PasswordResetToken token set token.usedAt = :usedAt "
            + "where token.user.id = :userId and token.usedAt is null")
    void invalidateUnusedByUserId(@Param("userId") UUID userId, @Param("usedAt") Instant usedAt);

    @Modifying
    @Query("delete from PasswordResetToken token where token.expiresAt < :instant")
    void deleteExpired(@Param("instant") Instant instant);
}
