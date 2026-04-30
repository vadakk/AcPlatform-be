package com.acplatform.pastoral;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AcGuideRepository extends JpaRepository<AcGuide, UUID> {

    List<AcGuide> findByPastoralYearId(UUID pastoralYearId);

    Optional<AcGuide> findByPastoralYearIdAndBranchId(UUID pastoralYearId, UUID branchId);

    /** The transversal guide (no specific branch) for a year. */
    Optional<AcGuide> findByPastoralYearIdAndBranchIsNull(UUID pastoralYearId);
}
