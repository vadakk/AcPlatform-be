package com.acplatform.formative;

import com.acplatform.common.BaseEntity;
import com.acplatform.common.enums.OverrideKind;
import com.acplatform.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Per-occurrence deviation from the recurrence pattern of a meeting.
 *
 * <p>{@code originalDate} is the date the recurrence engine would have
 * generated. Three kinds of override:</p>
 * <ul>
 *   <li>{@code CANCELLED}: skip this occurrence entirely.</li>
 *   <li>{@code RESCHEDULED}: replace this occurrence with one on
 *       {@code newDate} (and optional {@code newStartTime}/{@code newEndTime}).</li>
 *   <li>{@code KEEP_DESPITE_HOLIDAY}: force the occurrence to happen on
 *       {@code originalDate} even if the holiday calendar would skip it.</li>
 * </ul>
 *
 * <p>The {@code (meeting, original_date)} pair is unique.</p>
 */
@Entity
@Table(
    name = "meeting_occurrence_override",
    uniqueConstraints = @UniqueConstraint(
        name = "meeting_occ_override_uq",
        columnNames = {"meeting_id", "original_date"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeetingOccurrenceOverride extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meeting_id", nullable = false)
    private Meeting meeting;

    @Column(name = "original_date", nullable = false)
    private LocalDate originalDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "override_kind", nullable = false, length = 24)
    private OverrideKind overrideKind;

    @Column(name = "new_date")
    private LocalDate newDate;

    @Column(name = "new_start_time")
    private LocalTime newStartTime;

    @Column(name = "new_end_time")
    private LocalTime newEndTime;

    @Column(name = "note", columnDefinition = "text")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;
}
