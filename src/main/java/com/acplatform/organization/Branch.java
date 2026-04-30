package com.acplatform.organization;

import com.acplatform.common.BaseEntity;
import com.acplatform.common.enums.Sector;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * AC age-group articulation (lookup table seeded in V1).
 * Three sectors (ACR, GIOVANI, ADULTI) span 9 articulations.
 */
@Entity
@Table(name = "branch")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Branch extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "sector", nullable = false, length = 16)
    private Sector sector;

    @Column(name = "code", nullable = false, unique = true, length = 64)
    private String code;

    @Column(name = "label", nullable = false, length = 64)
    private String label;

    @Column(name = "age_min")
    private Short ageMin;

    @Column(name = "age_max")
    private Short ageMax;

    @Column(name = "display_order", nullable = false)
    private Short displayOrder;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;
}
