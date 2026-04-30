package com.acplatform.initiative;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InitiativeSlotRepository extends JpaRepository<InitiativeSlot, UUID> {

    @Query("""
        select s from InitiativeSlot s
         where s.initiative.id = :initiativeId
         order by s.dayDate, s.startTime, s.orderIndex
        """)
    List<InitiativeSlot> findByInitiativeIdOrdered(@Param("initiativeId") UUID initiativeId);
}
