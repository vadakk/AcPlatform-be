package com.acplatform.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Revokes all live refresh tokens belonging to a user. Used both at
     * logout (best-effort family revocation) and on refresh-token reuse
     * detection.
     */
    @Modifying
    @Query("""
        update RefreshToken rt
           set rt.revokedAt = :now
         where rt.user.id = :userId
           and rt.revokedAt is null
        """)
    int revokeAllForUser(@Param("userId") UUID userId,
                         @Param("now") OffsetDateTime now);
}
