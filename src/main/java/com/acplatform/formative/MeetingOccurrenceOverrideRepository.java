package com.acplatform.formative;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingOccurrenceOverrideRepository extends JpaRepository<MeetingOccurrenceOverride, UUID> {

    List<MeetingOccurrenceOverride> findByMeetingId(UUID meetingId);

    List<MeetingOccurrenceOverride> findByMeetingIdAndOriginalDateBetween(
            UUID meetingId, LocalDate from, LocalDate to);

    Optional<MeetingOccurrenceOverride> findByMeetingIdAndOriginalDate(
            UUID meetingId, LocalDate originalDate);

    void deleteByMeetingId(UUID meetingId);
}
