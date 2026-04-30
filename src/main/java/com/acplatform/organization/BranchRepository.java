package com.acplatform.organization;

import com.acplatform.common.enums.Sector;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Lookup table: 9 rows seeded by V1 migration. Effectively read-only at
 * runtime, so finder methods are cheap and could be cached at service level.
 */
@Repository
public interface BranchRepository extends JpaRepository<Branch, UUID> {

    Optional<Branch> findByCode(String code);

    List<Branch> findBySectorOrderByDisplayOrder(Sector sector);

    List<Branch> findAllByOrderByDisplayOrder();
}
