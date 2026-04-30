package com.acplatform.organization;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DioceseRepository extends JpaRepository<Diocese, UUID> {

    Optional<Diocese> findByCode(String code);

    List<Diocese> findByRegionIdOrderByName(UUID regionId);
}
