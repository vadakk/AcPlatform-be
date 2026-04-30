-- =========================================================
-- V5: AI features - generation audit log and RAG corpus.
-- Requires the `vector` extension (pgvector).
-- =========================================================

CREATE EXTENSION IF NOT EXISTS vector;

-- ---------------------------------------------------------
-- ai_generation: audit log of every AI invocation
-- (rewrite/improve from a draft text). Used for cost tracking
-- and acceptance-rate analytics.
-- ---------------------------------------------------------
CREATE TABLE ai_generation (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID REFERENCES app_user(id) ON DELETE SET NULL,
    entity_type     VARCHAR(64) NOT NULL,
    entity_id       UUID,
    field_name      VARCHAR(64) NOT NULL,
    input_text      TEXT NOT NULL,
    output_text     TEXT NOT NULL,
    prompt_version  VARCHAR(32),
    model           VARCHAR(64) NOT NULL,
    tokens_input    INTEGER,
    tokens_output   INTEGER,
    latency_ms      INTEGER,
    accepted        BOOLEAN,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_generation_user    ON ai_generation(user_id);
CREATE INDEX idx_ai_generation_entity  ON ai_generation(entity_type, entity_id);
CREATE INDEX idx_ai_generation_created ON ai_generation(created_at);

-- ---------------------------------------------------------
-- corpus_entry: approved content used by RAG.
-- One source record (e.g. a meeting objective) may produce 1+ entries
-- via chunking. Embedding dimension is 1536 (OpenAI text-embedding-3-small);
-- adjust by ALTER TABLE if a different model is adopted.
-- ---------------------------------------------------------
CREATE TABLE corpus_entry (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_entity_type  VARCHAR(64) NOT NULL,
    source_entity_id    UUID NOT NULL,
    field_name          VARCHAR(64) NOT NULL,
    chunk_index         INTEGER NOT NULL DEFAULT 0,
    text_content        TEXT NOT NULL,
    embedding           vector(1536),
    pastoral_year_id    UUID REFERENCES pastoral_year(id) ON DELETE SET NULL,
    visibility          VARCHAR(16) NOT NULL,
    curated             BOOLEAN NOT NULL DEFAULT FALSE,
    approved_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT corpus_entry_visibility_chk
        CHECK (visibility IN ('PRIVATO', 'PARROCCHIA', 'DIOCESI', 'REGIONE', 'PUBBLICO')),
    CONSTRAINT corpus_entry_uq
        UNIQUE (source_entity_type, source_entity_id, field_name, chunk_index)
);

CREATE INDEX idx_corpus_entry_source     ON corpus_entry(source_entity_type, source_entity_id);
CREATE INDEX idx_corpus_entry_visibility ON corpus_entry(visibility);
CREATE INDEX idx_corpus_entry_year       ON corpus_entry(pastoral_year_id);
CREATE INDEX idx_corpus_entry_curated    ON corpus_entry(curated) WHERE curated = TRUE;

-- HNSW index for cosine-similarity kNN. Tune m / ef_construction in production.
CREATE INDEX idx_corpus_entry_embedding_hnsw
    ON corpus_entry USING hnsw (embedding vector_cosine_ops);

CREATE TRIGGER trg_corpus_entry_updated_at
    BEFORE UPDATE ON corpus_entry
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- corpus_entry_branch: branches associated with a corpus entry.
-- Mirrors initiative_participating_branch; allows RAG retrieval
-- to be filtered by branch (or sector via JOIN with `branch`).
-- ---------------------------------------------------------
CREATE TABLE corpus_entry_branch (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    corpus_entry_id  UUID NOT NULL REFERENCES corpus_entry(id) ON DELETE CASCADE,
    branch_id        UUID NOT NULL REFERENCES branch(id)       ON DELETE RESTRICT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT corpus_entry_branch_uq UNIQUE (corpus_entry_id, branch_id)
);

CREATE INDEX idx_corpus_entry_branch_entry  ON corpus_entry_branch(corpus_entry_id);
CREATE INDEX idx_corpus_entry_branch_branch ON corpus_entry_branch(branch_id);
