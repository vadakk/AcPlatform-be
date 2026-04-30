package com.acplatform.organization;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AcGroupRepository extends JpaRepository<AcGroup, UUID> {

    List<AcGroup> findByParishIdOrderByCreatedAt(UUID parishId);

    Optional<AcGroup> findByParishIdAndBranchId(UUID parishId, UUID branchId);
}
