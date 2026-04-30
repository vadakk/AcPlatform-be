package com.acplatform.formative;

import com.acplatform.common.BaseEntity;
import com.acplatform.common.enums.TextStatus;
import com.acplatform.organization.AcGroup;
import com.acplatform.pastoral.AcGuideModule;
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
 * A local sequence of meetings for a single ac_group within a pastoral year.
 * May optionally reference an ac_guide_module as a thematic link.
 */
@Entity
@Table(name = "module")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Module extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pastoral_year_id", nullable = false)
    private PastoralYear pastoralYear;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ac_group_id", nullable = false)
    private AcGroup acGroup;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "objective", columnDefinition = "text")
    private String objective;

    @Enumerated(EnumType.STRING)
    @Column(name = "objective_status", nullable = false, length = 16)
    private TextStatus objectiveStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "guide_module_id")
    private AcGuideModule guideModule;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;
}
