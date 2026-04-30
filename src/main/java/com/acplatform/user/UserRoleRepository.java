package com.acplatform.user;

import com.acplatform.common.enums.Level;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    /**
     * All currently-effective roles for a user (not revoked).
     * Hot path: invoked by the authorization layer on every authenticated
     * request; consider caching at the service level.
     */
    @Query("""
        select ur from UserRole ur
         where ur.user.id = :userId
           and ur.revokedAt is null
        """)
    List<UserRole> findActiveByUserId(@Param("userId") UUID userId);

    List<UserRole> findByUserIdAndRoleAndLevel(UUID userId, Role role, Level level);

    List<UserRole> findByLevelAndParishId(Level level, UUID parishId);

    List<UserRole> findByLevelAndDioceseId(Level level, UUID dioceseId);

    List<UserRole> findByLevelAndRegionId(Level level, UUID regionId);

    boolean existsByUserIdAndRoleAndLevelAndRevokedAtIsNull(UUID userId, Role role, Level level);

    /**
     * All active roles on a given entity (used by admin panel and self-registration).
     * Pass null for the FK params that don't apply to the level (e.g., NAZIONALE: all null).
     */
    @Query("""
        select ur from UserRole ur
        join fetch ur.user
        where ur.level = :level
          and ur.revokedAt is null
          and (:parishId  is null or ur.parish.id  = :parishId)
          and (:dioceseId is null or ur.diocese.id = :dioceseId)
          and (:regionId  is null or ur.region.id  = :regionId)
        order by ur.grantedAt
        """)
    List<UserRole> findActiveByEntity(@Param("level") Level level,
                                      @Param("parishId") UUID parishId,
                                      @Param("dioceseId") UUID dioceseId,
                                      @Param("regionId") UUID regionId);

    /**
     * Checks whether a user holds a specific role (active) on the given entity.
     */
    @Query("""
        select count(ur) > 0 from UserRole ur
        where ur.user.id = :userId
          and ur.role = :role
          and ur.level = :level
          and ur.revokedAt is null
          and (:parishId  is null or ur.parish.id  = :parishId)
          and (:dioceseId is null or ur.diocese.id = :dioceseId)
          and (:regionId  is null or ur.region.id  = :regionId)
        """)
    boolean existsActive(@Param("userId") UUID userId,
                         @Param("role") Role role,
                         @Param("level") Level level,
                         @Param("parishId") UUID parishId,
                         @Param("dioceseId") UUID dioceseId,
                         @Param("regionId") UUID regionId);

    /**
     * All active roles held by a user on a specific entity (used to revoke on remove-member).
     */
    @Query("""
        select ur from UserRole ur
        where ur.user.id = :userId
          and ur.level = :level
          and ur.revokedAt is null
          and (:parishId  is null or ur.parish.id  = :parishId)
          and (:dioceseId is null or ur.diocese.id = :dioceseId)
          and (:regionId  is null or ur.region.id  = :regionId)
        """)
    List<UserRole> findActiveByUserAndEntity(@Param("userId") UUID userId,
                                             @Param("level") Level level,
                                             @Param("parishId") UUID parishId,
                                             @Param("dioceseId") UUID dioceseId,
                                             @Param("regionId") UUID regionId);
}
