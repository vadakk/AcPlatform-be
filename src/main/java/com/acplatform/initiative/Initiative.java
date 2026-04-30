package com.acplatform.initiative;

import com.acplatform.common.BaseEntity;
import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.TextStatus;
import com.acplatform.common.enums.Visibility;
import com.acplatform.organization.Diocese;
import com.acplatform.organization.Parish;
import com.acplatform.organization.Region;
import com.acplatform.pastoral.PastoralYear;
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
 * A non-recurring AC event (camp, retreat, festival, half-day...).
 * The `level` enum drives ownership; exactly one of (parish, diocese,
 * region) is non-null and matches the level (NAZIONALE has all three null).
 * `kindLabel` is free text so the catalogue does not have to be coded.
 */
@Entity
@Table(name = "initiative")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Initiative extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pastoral_year_id", nullable = false)
    private PastoralYear pastoralYear;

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

    @Column(name = "kind_label", nullable = false, length = 128)
    private String kindLabel;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "objective", columnDefinition = "text")
    private String objective;

    @Enumerated(EnumType.STRING)
    @Column(name = "objective_status", nullable = false, length = 16)
    private TextStatus objectiveStatus;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "location", length = 512)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 16)
    private Visibility visibility;

    /** Null = draft (not on calendars). Non-null = published. */
    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;
}
