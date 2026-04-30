package com.acplatform.initiative.dto;

import com.acplatform.formative.dto.MeetingDto;

import java.util.List;

/**
 * Full internal schedule of an initiative: structured meetings + lightweight
 * slots, each sorted by day and start time. The client merges them by day_date
 * to render a unified timeline.
 */
public record InitiativeScheduleDto(
        InitiativeDto initiative,
        List<MeetingDto> meetings,
        List<InitiativeSlotDto> slots
) {}
