package com.acplatform.pastoral;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PastoralYearRepository extends JpaRepository<PastoralYear, UUID> {

    /**
     * Returns the active pastoral year, if any. The DB enforces that at
     * most one row has {@code is_active = TRUE} via a partial unique index.
     */
    Optional<PastoralYear> findByIsActiveTrue();

    Optional<PastoralYear> findByLabel(String label);

    List<PastoralYear> findByDeletedAtIsNullOrderByStartDateDesc();

    /**
     * Locates the pastoral year that contains the given date, if any.
     * Useful for placing freshly created content into the correct year
     * automatically.
     */
    Optional<PastoralYear> findByStartDateLessThanEqualAndEndDateGreaterThanEqual(
        LocalDate start, LocalDate end);
}
