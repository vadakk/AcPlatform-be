-- =========================================================
-- V15: AC Guide restructure.
--   - Drop PDF-oriented columns from ac_guide; add description/objective/gospel_passage.
--   - New table ac_guide_module (chapters of the guide).
--   - module: drop source/guide_objective_id; add guide_module_id FK.
--   - Drop extracted_objective (no longer needed).
-- =========================================================

-- ---------------------------------------------------------
-- 1. ac_guide: drop PDF columns, add content columns
-- ---------------------------------------------------------
ALTER TABLE ac_guide
    DROP COLUMN IF EXISTS file_id,
    DROP COLUMN IF EXISTS processed_at,
    ADD COLUMN description   TEXT,
    ADD COLUMN objective     TEXT,
    ADD COLUMN gospel_passage TEXT;

-- ---------------------------------------------------------
-- 2. ac_guide_module: chapters of a guide
-- ---------------------------------------------------------
CREATE TABLE ac_guide_module (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ac_guide_id      UUID NOT NULL REFERENCES ac_guide(id) ON DELETE CASCADE,
    title            VARCHAR(255) NOT NULL,
    description      TEXT,
    objective        TEXT,
    biblical_passage VARCHAR(255),
    order_index      SMALLINT NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ac_guide_module_guide ON ac_guide_module(ac_guide_id);
CREATE INDEX idx_ac_guide_module_order ON ac_guide_module(ac_guide_id, order_index);

CREATE TRIGGER trg_ac_guide_module_updated_at
    BEFORE UPDATE ON ac_guide_module
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- 3. module: drop source/guide_objective_id, add guide_module_id
-- ---------------------------------------------------------
ALTER TABLE module
    DROP COLUMN IF EXISTS source,
    DROP COLUMN IF EXISTS guide_objective_id,
    ADD COLUMN guide_module_id UUID REFERENCES ac_guide_module(id) ON DELETE SET NULL;

CREATE INDEX idx_module_guide_module ON module(guide_module_id);

-- ---------------------------------------------------------
-- 4. Drop extracted_objective (after removing the FK from module)
-- ---------------------------------------------------------
DROP TABLE IF EXISTS extracted_objective;
