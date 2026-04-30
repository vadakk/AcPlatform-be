package com.acplatform.initiative;

import com.acplatform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import java.time.LocalTime;

/**
 * Lightweight time-slot inside an initiative for non-meeting items:
 * meals, mass, compline, evening activities, etc.
 * These slots appear only in the initiative's internal schedule,
 * never on the general parish/diocesan calendar.
 */
@Entity
@Table(name = "initiative_slot")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitiativeSlot extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "initiative_id", nullable = false)
    private Initiative initiative;

    @Column(name = "title", nullable = false, length = 256)
    private String title;

    @Column(name = "day_date", nullable = false)
    private LocalDate dayDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "order_index", nullable = false)
    private Short orderIndex;
}
