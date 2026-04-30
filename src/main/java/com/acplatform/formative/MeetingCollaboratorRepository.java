package com.acplatform.formative;

import com.acplatform.common.enums.AccessRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingCollaboratorRepository extends JpaRepository<MeetingCollaborator, UUID> {

    List<MeetingCollaborator> findByMeetingId(UUID meetingId);

    List<MeetingCollaborator> findByUserId(UUID userId);

    Optional<MeetingCollaborator> findByMeetingIdAndUserId(UUID meetingId, UUID userId);

    boolean existsByMeetingIdAndUserIdAndAccessRole(UUID meetingId, UUID userId, AccessRole accessRole);
}
