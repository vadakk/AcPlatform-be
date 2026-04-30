package com.acplatform.initiative;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InitiativeParticipatingBranchRepository
    extends JpaRepository<InitiativeParticipatingBranch, UUID> {

    List<InitiativeParticipatingBranch> findByInitiativeId(UUID initiativeId);

    void deleteByInitiativeIdAndBranchId(UUID initiativeId, UUID branchId);

    long countByInitiativeId(UUID initiativeId);
}
