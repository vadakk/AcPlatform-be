package com.acplatform.formative;

import com.acplatform.common.enums.Visibility;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface MeetingRepository extends JpaRepository<Meeting, UUID> {

    List<Meeting> findByModuleIdAndDeletedAtIsNullOrderByScheduledAt(UUID moduleId);

    /**
     * Calendar query: meetings scheduled in a window, regardless of
     * module. The visibility filter is applied at service level after
     * computing the requesting user's reach (parish, diocese, region).
     */
    @Query("""
        select m from Meeting m
         where m.scheduledAt between :from and :to
           and m.deletedAt is null
        """)
    List<Meeting> findScheduledBetween(@Param("from") OffsetDateTime from,
                                       @Param("to") OffsetDateTime to);

    long countByModuleIdAndDeletedAtIsNull(UUID moduleId);

    List<Meeting> findByInitiativeIdAndDeletedAtIsNullOrderByScheduledAt(UUID initiativeId);

    List<Meeting> findByVisibilityAndDeletedAtIsNull(Visibility visibility);

    /**
     * Returns all published meetings that could have at least one occurrence
     * in the half-open window [fromDt, toDt). Covers both single (UNA_TANTUM)
     * and recurring meetings; the caller must expand and filter occurrences.
     *
     * Logic:
     *  - UNA_TANTUM : scheduledAt is within the window.
     *  - Recurring  : series starts before the window end AND series ends
     *                 at or after the window start (recurrenceUntil >= fromDate).
     */
    @Query("""
        select m from Meeting m
         where m.deletedAt is null
           and m.publishedAt is not null
           and m.initiative is null
           and m.scheduledAt < :toDt
           and (
             (m.recurrence = com.acplatform.common.enums.Recurrence.UNA_TANTUM
              and m.scheduledAt >= :fromDt)
             or
             (m.recurrence <> com.acplatform.common.enums.Recurrence.UNA_TANTUM
              and (m.recurrenceUntil is null or m.recurrenceUntil >= :fromDate))
           )
        """)
    List<Meeting> findActiveForCalendar(
            @Param("fromDate") LocalDate fromDate,
            @Param("fromDt")   OffsetDateTime fromDt,
            @Param("toDt")     OffsetDateTime toDt);
}
