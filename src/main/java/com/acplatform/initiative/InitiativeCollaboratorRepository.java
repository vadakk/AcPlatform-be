package com.acplatform.initiative;

import com.acplatform.common.enums.AccessRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InitiativeCollaboratorRepository
    extends JpaRepository<InitiativeCollaborator, UUID> {

    List<InitiativeCollaborator> findByInitiativeId(UUID initiativeId);

    List<InitiativeCollaborator> findByUserId(UUID userId);

    Optional<InitiativeCollaborator> findByInitiativeIdAndUserId(UUID initiativeId, UUID userId);

    boolean existsByInitiativeIdAndUserIdAndAccessRole(
        UUID initiativeId, UUID userId, AccessRole accessRole);
}
