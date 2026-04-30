package com.acplatform.ai;

import com.acplatform.common.enums.Visibility;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for the RAG corpus.
 *
 * <p><strong>Note on kNN:</strong> the cosine-similarity nearest-neighbor
 * lookup against the {@code embedding vector(1536)} column is not exposed
 * here through Spring Data: it requires a native query with the pgvector
 * {@code <=>} operator and a parameterized vector. That query lives in
 * the AI service layer (planned alongside Hibernate UserType registration
 * for {@code com.pgvector}).</p>
 */
@Repository
public interface CorpusEntryRepository extends JpaRepository<CorpusEntry, UUID> {

    List<CorpusEntry> findBySourceEntityTypeAndSourceEntityId(
        String sourceEntityType, UUID sourceEntityId);

    List<CorpusEntry> findByVisibilityAndCuratedTrue(Visibility visibility);

    /**
     * Removes all chunks generated from a given source record. Invoked
     * when the source content is deleted or its visibility drops to
     * PRIVATO (no longer eligible for the corpus).
     */
    @Modifying
    @Query("""
        delete from CorpusEntry ce
         where ce.sourceEntityType = :type
           and ce.sourceEntityId   = :id
        """)
    int deleteAllForSource(@Param("type") String sourceEntityType,
                           @Param("id") UUID sourceEntityId);
}
