package com.acplatform.ai;

import com.acplatform.common.BaseEntity;
import com.acplatform.common.enums.Visibility;
import com.acplatform.pastoral.PastoralYear;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Approved content used as a RAG retrieval source.
 * The (sourceEntityType, sourceEntityId) pair points back to the originating
 * record (meeting, initiative_activity, ...). One source can produce 1+
 * entries via chunking; `chunkIndex` disambiguates the slices.
 *
 * <p>Embedding is mapped as `float[]` against the pgvector column
 * `vector(1536)` (OpenAI text-embedding-3-small). A proper Hibernate user
 * type or `com.pgvector` integration will be wired up in the AI service
 * layer; the column definition keeps the DB-side representation correct
 * even before the user type is registered.</p>
 */
@Entity
@Table(
    name = "corpus_entry",
    uniqueConstraints = @UniqueConstraint(
        name = "corpus_entry_uq",
        columnNames = {"source_entity_type", "source_entity_id", "field_name", "chunk_index"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CorpusEntry extends BaseEntity {

    @Column(name = "source_entity_type", nullable = false, length = 64)
    private String sourceEntityType;

    @Column(name = "source_entity_id", nullable = false)
    private UUID sourceEntityId;

    @Column(name = "field_name", nullable = false, length = 64)
    private String fieldName;

    @Column(name = "chunk_index", nullable = false)
    private Integer chunkIndex;

    @Column(name = "text_content", nullable = false, columnDefinition = "text")
    private String textContent;

    // TODO: register a Hibernate UserType for pgvector (com.pgvector:pgvector)
    // so this maps natively. For now the column definition pins the DB side.
    @Column(name = "embedding", columnDefinition = "vector(1536)")
    private float[] embedding;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pastoral_year_id")
    private PastoralYear pastoralYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 16)
    private Visibility visibility;

    @Column(name = "curated", nullable = false)
    private Boolean curated;

    @Column(name = "approved_at", nullable = false)
    private OffsetDateTime approvedAt;
}
