package com.udyamsetu.repository;

import com.udyamsetu.entity.AuthSessionEntity;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthSessionRepository extends JpaRepository<AuthSessionEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM AuthSessionEntity s WHERE s.tokenHash = :tokenHash")
    Optional<AuthSessionEntity> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Query("""
            SELECT COUNT(s) > 0 FROM AuthSessionEntity s
            WHERE s.sessionId = :sessionId
              AND s.userId = :userId
              AND s.revokedAt IS NULL
              AND s.consumedAt IS NULL
              AND s.expiresAt > :now
              AND s.createdAt > :idleCutoff
            """)
    boolean isSessionActive(
            @Param("sessionId") UUID sessionId,
            @Param("userId") UUID userId,
            @Param("now") Instant now,
            @Param("idleCutoff") Instant idleCutoff
    );

    @Modifying
    @Query("""
            UPDATE AuthSessionEntity s
            SET s.revokedAt = :now, s.revocationReason = :reason
            WHERE s.sessionId = :sessionId AND s.revokedAt IS NULL
            """)
    int revokeSession(@Param("sessionId") UUID sessionId, @Param("reason") String reason, @Param("now") Instant now);

    @Modifying
    @Query("""
            UPDATE AuthSessionEntity s
            SET s.revokedAt = :now, s.revocationReason = :reason
            WHERE s.userId = :userId AND s.revokedAt IS NULL
            """)
    int revokeUserSessions(@Param("userId") UUID userId, @Param("reason") String reason, @Param("now") Instant now);
}
