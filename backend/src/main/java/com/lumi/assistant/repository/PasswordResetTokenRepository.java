package com.lumi.assistant.repository;

import com.lumi.assistant.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
    Optional<PasswordResetToken> findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(String tokenHash, LocalDateTime now);

    /**
     * Invalidates all outstanding tokens for a user by marking them used, rather
     * than deleting them, so the audit trail is retained. Compatible with
     * trg_reset_token_immutable: only used_at changes, and only on rows where it
     * is still NULL.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PasswordResetToken t set t.usedAt = :now "
            + "where t.user.userId = :userId and t.usedAt is null")
    int invalidateUnusedByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    /**
     * Atomically consumes a token: the UPDATE only matches a row that is still
     * unused and unexpired, so two concurrent requests cannot both succeed.
     * Returns 1 for the winner and 0 for every loser.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PasswordResetToken t set t.usedAt = :now "
            + "where t.tokenHash = :tokenHash and t.usedAt is null and t.expiresAt > :now")
    int consumeIfUnused(@Param("tokenHash") String tokenHash, @Param("now") LocalDateTime now);
}
