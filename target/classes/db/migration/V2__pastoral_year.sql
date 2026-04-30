-- =========================================================
-- V2: pastoral year, AC guide(s), extracted objectives.
-- =========================================================

-- ---------------------------------------------------------
-- pastoral_year: September - August academic-style year.
-- Exactly one row may have is_active = TRUE at any time.
-- ---------------------------------------------------------
CREATE TABLE pastoral_year (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    label                VARCHAR(16) NOT NULL UNIQUE,
    start_date           DATE NOT NULL,
    end_date             DATE NOT NULL,
    triennial_objective  TEXT,
    annual_objective     TEXT,
    is_active            BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at           TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pastoral_year_dates_chk CHECK (start_date < end_date)
);

-- Partial unique index: at most one active pastoral year.
CREATE UNIQUE INDEX uq_pastoral_year_active
    ON pastoral_year (is_active) WHERE is_active = TRUE;

CREATE TRIGGER trg_pastoral_year_updated_at
    BEFORE UPDATE ON pastoral_year
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- ac_guide: PDF guide for a pastoral year, optionally per branch.
-- Multiple guides per year (one per branch + an optional transversal one).
-- ---------------------------------------------------------
CREATE TABLE ac_guide (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pastoral_year_id  UUID NOT NULL REFERENCES pastoral_year(id) ON DELETE CASCADE,
    branch_id         UUID REFERENCES branch(id) ON DELETE RESTRICT,
    file_id           UUID NOT NULL REFERENCES stored_file(id) ON DELETE RESTRICT,
    uploaded_by       UUID REFERENCES app_user(id) ON DELETE SET NULL,
    title             VARCHAR(255),
    processed_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ac_guide_year   ON ac_guide(pastoral_year_id);
CREATE INDEX idx_ac_guide_branch ON ac_guide(branch_id);

-- One guide per (year, branch). NULL branch is allowed (transversal) and
-- counts as a single distinct slot via a sentinel UUID.
CREATE UNIQUE INDEX uq_ac_guide_year_branch
    ON ac_guide (
        pastoral_year_id,
        COALESCE(branch_id, '00000000-0000-0000-0000-000000000000'::UUID)
    );

CREATE TRIGGER trg_ac_guide_updated_at
    BEFORE UPDATE ON ac_guide
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- extracted_objective: objectives extracted from the AC guide PDF.
-- Linked from `module.guide_objective_id` as suggestions.
-- ---------------------------------------------------------
CREATE TABLE extracted_objective (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ac_guide_id     UUID NOT NULL REFERENCES ac_guide(id) ON DELETE CASCADE,
    scope           VARCHAR(16) NOT NULL,
    title           VARCHAR(255),
    text            TEXT NOT NULL,
    page_reference  INTEGER,
    order_index     INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT extracted_objective_scope_chk
        CHECK (scope IN ('ANNUAL', 'MODULE'))
);

CREATE INDEX idx_extracted_objective_guide ON extracted_objective(ac_guide_id);
CREATE INDEX idx_extracted_objective_scope ON extracted_objective(scope);

CREATE TRIGGER trg_extracted_objective_updated_at
    BEFORE UPDATE ON extracted_objective
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
