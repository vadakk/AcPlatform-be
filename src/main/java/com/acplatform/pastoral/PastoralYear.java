package com.acplatform.pastoral;

import com.acplatform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * September - August academic-style year. At most one row has is_active = TRUE.
 */
@Entity
@Table(name = "pastoral_year")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PastoralYear extends BaseEntity {

    @Column(name = "label", nullable = false, unique = true, length = 16)
    private String label;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "triennial_objective", columnDefinition = "text")
    private String triennialObjective;

    @Column(name = "annual_objective", columnDefinition = "text")
    private String annualObjective;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;
}
