-- =========================================================
-- V9: meeting branches (M:N) and per-occurrence overrides.
--
-- meeting_branch: which AC branches a meeting targets.
--   For an intergenerazionale meeting (e.g. "incontro famiglia AC")
--   multiple rows are inserted - one per branch.
--   For a parochial meeting attached to a module, the branch is
--   logically derived from the module's ac_group; the service layer
--   keeps this junction in sync so calendar queries can JOIN
--   uniformly.
--
-- meeting_occurrence_override: per-occurrence deviations of a
-- recurrent meeting. Three kinds:
--   - CANCELLED: this occurrence is skipped
--   - RESCHEDULED: this occurrence is moved to a new date/time
--   - KEEP_DESPITE_HOLIDAY: forces the occurrence on a date that
--     would otherwise be skipped because of an Italian holiday
-- =========================================================

CREATE TABLE meeting_branch (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id  UUID NOT NULL REFERENCES meeting(id) ON DELETE CASCADE,
    branch_id   UUID NOT NULL REFERENCES branch(id)  ON DELETE RESTRICT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT meeting_branch_uq UNIQUE (meeting_id, branch_id)
);

CREATE INDEX idx_meeting_branch_meeting ON meeting_branch(meeting_id);
CREATE INDEX idx_meeting_branch_branch  ON meeting_branch(branch_id);

CREATE TABLE meeting_occurrence_override (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id      UUID NOT NULL REFERENCES meeting(id) ON DELETE CASCADE,
    original_date   DATE NOT NULL,
    override_kind   VARCHAR(24) NOT NULL,
    new_date        DATE,
    new_start_time  TIME,
    new_end_time    TIME,
    note            TEXT,
    created_by      UUID REFERENCES app_user(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT meeting_occ_override_kind_chk
        CHECK (override_kind IN ('CANCELLED', 'RESCHEDULED', 'KEEP_DESPITE_HOLIDAY')),
    CONSTRAINT meeting_occ_override_payload_chk CHECK (
           (override_kind = 'CANCELLED'            AND new_date IS NULL)
        OR (override_kind = 'RESCHEDULED'          AND new_date IS NOT NULL)
        OR (override_kind = 'KEEP_DESPITE_HOLIDAY' AND new_date IS NULL)
    ),
    CONSTRAINT meeting_occ_override_time_chk CHECK (
        new_start_time IS NULL OR new_end_time IS NULL OR new_start_time < new_end_time
    ),
    CONSTRAINT meeting_occ_override_uq UNIQUE (meeting_id, original_date)
);

CREATE INDEX idx_meeting_occ_override_meeting ON meeting_occurrence_override(meeting_id);

CREATE TRIGGER trg_meeting_occurrence_override_updated_at
    BEFORE UPDATE ON meeting_occurrence_override
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
