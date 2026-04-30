package com.acplatform.formative;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MeetingBranchRepository extends JpaRepository<MeetingBranch, UUID> {

    List<MeetingBranch> findByMeetingId(UUID meetingId);

    void deleteByMeetingId(UUID meetingId);
}
