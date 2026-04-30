package com.acplatform.formative;

import com.acplatform.common.enums.ResourceKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MeetingResourceRepository extends JpaRepository<MeetingResource, UUID> {

    List<MeetingResource> findByMeetingId(UUID meetingId);

    List<MeetingResource> findByMeetingIdAndKind(UUID meetingId, ResourceKind kind);
}
