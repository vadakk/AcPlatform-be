package com.acplatform.ai;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CorpusEntryBranchRepository extends JpaRepository<CorpusEntryBranch, UUID> {

    List<CorpusEntryBranch> findByCorpusEntryId(UUID corpusEntryId);

    void deleteByCorpusEntryId(UUID corpusEntryId);
}
