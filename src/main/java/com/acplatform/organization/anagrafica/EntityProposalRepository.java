package com.acplatform.organization.anagrafica;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EntityProposalRepository extends JpaRepository<EntityProposal, UUID> {

    List<EntityProposal> findByStatusOrderByCreatedAtAsc(ProposalStatus status);

    List<EntityProposal> findByProposedByIdOrderByCreatedAtDesc(UUID userId);
}
