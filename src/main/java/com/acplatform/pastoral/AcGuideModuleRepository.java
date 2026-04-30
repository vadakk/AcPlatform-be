package com.acplatform.pastoral;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AcGuideModuleRepository extends JpaRepository<AcGuideModule, UUID> {

    List<AcGuideModule> findByAcGuideIdOrderByOrderIndexAsc(UUID acGuideId);
}
