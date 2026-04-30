package com.acplatform.ai;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.UUID;

@Repository
public interface AiGenerationRepository extends JpaRepository<AiGeneration, UUID> {

    Page<AiGeneration> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<AiGeneration> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
        String entityType, UUID entityId, Pageable pageable);

    long countByCreatedAtAfter(OffsetDateTime since);

    long countByUserIdAndAcceptedAndCreatedAtAfter(UUID userId, Boolean accepted, OffsetDateTime since);
}
