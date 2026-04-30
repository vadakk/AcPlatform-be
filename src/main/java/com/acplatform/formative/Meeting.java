package com.acplatform.formative;

import com.acplatform.common.BaseEntity;
import com.acplatform.initiative.Initiative;
import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.Recurrence;
import com.acplatform.common.enums.TextStatus;
import com.acplatform.common.enums.Visibility;
import com.acplatform.organization.Diocese;
import com.acplatform.organization.Parish;
import com.acplatform.organization.Region;
import com.acplatform.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * A formative meeting.
 *
 * <p>The two-axis visibility model applies:</p>
 * <ul>
 *   <li><strong>Scope</strong> (who sees it on a calendar) is determined
 *       by {@link #level} + the matching polymorphic entity FK plus
 *       {@link #publishedAt}: a {@code null} {@code publishedAt} keeps
 *       the meeting as a draft, invisible on calendars.</li>
 *   <li><strong>Content visibility</strong> ({@link #visibility}) is
 *       independent: {@code RISERVATO} hides objective/activity from
 *       non-collaborators even if the meeting is published.</li>
 * </ul>
 *
 * <p>{@link #module} is mandatory only for parochial meetings tied to a
 * formative path; meetings at higher levels (diocesan / regional /
 * national) are standalone.</p>
 */
@Entity
@Table(name = "meeting")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Meeting extends BaseEntity {

    // ---- structural ------------------------------------------------------

    @Enumerated(EnumType.STRING)
    @Column(name = "level", nullable = false, length = 20)
    private Level level;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parish_id")
    private Parish parish;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "diocese_id")
    private Diocese diocese;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id")
    private Module module;

    /**
     * Non-null when this meeting belongs to an initiative (camp, retreat, etc.).
     * Initiative-owned meetings are hidden from the general calendar and
     * must not have a module assigned.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "initiative_id")
    private Initiative initiative;

    // ---- content ---------------------------------------------------------

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "objective", columnDefinition = "text")
    private String objective;

    @Enumerated(EnumType.STRING)
    @Column(name = "objective_status", nullable = false, length = 16)
    private TextStatus objectiveStatus;

    @Column(name = "gospel_passage", length = 128)
    private String gospelPassage;

    @Column(name = "gospel_text", columnDefinition = "text")
    private String gospelText;

    @Column(name = "activity_description", columnDefinition = "text")
    private String activityDescription;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_status", nullable = false, length = 16)
    private TextStatus activityStatus;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    // ---- visibility & publication ---------------------------------------

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 16)
    private Visibility visibility;

    /**
     * Null = draft (not on any calendar).
     * Non-null = published; the timestamp is the moment of publication.
     */
    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    // ---- scheduling & recurrence ----------------------------------------

    @Column(name = "scheduled_at")
    private OffsetDateTime scheduledAt;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "recurrence", nullable = false, length = 16)
    private Recurrence recurrence;

    /** End of the recurrence series (inclusive). Required if recurrence != UNA_TANTUM. */
    @Column(name = "recurrence_until")
    private LocalDate recurrenceUntil;

    // ---- bookkeeping -----------------------------------------------------

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;
}
