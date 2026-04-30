-- =========================================================
-- V4: initiatives (camps, retreats, festivals, half-day events, ...)
--     with their day/activity hierarchy, resources and collaborators.
-- =========================================================

-- ---------------------------------------------------------
-- initiative: a non-recurring AC event with explicit dates and location.
-- The `level` (parocchiale/diocesano/regionale/nazionale) drives ownership;
-- `kind_label` is free text ("Campo estivo", "Festissima", "Mezza giornata"...).
-- ---------------------------------------------------------
CREATE TABLE initiative (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pastoral_year_id  UUID NOT NULL REFERENCES pastoral_year(id) ON DELETE CASCADE,
    level             VARCHAR(20) NOT NULL,
    parish_id         UUID REFERENCES parish(id)  ON DELETE CASCADE,
    diocese_id        UUID REFERENCES diocese(id) ON DELETE CASCADE,
    region_id         UUID REFERENCES region(id)  ON DELETE CASCADE,
    kind_label        VARCHAR(128) NOT NULL,
    title             VARCHAR(255) NOT NULL,
    objective         TEXT,
    objective_status  VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    start_date        DATE NOT NULL,
    end_date          DATE NOT NULL,
    location          VARCHAR(512),
    visibility        VARCHAR(16) NOT NULL DEFAULT 'PRIVATO',
    created_by        UUID REFERENCES app_user(id) ON DELETE SET NULL,
    deleted_at        TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT initiative_level_chk
        CHECK (level IN ('PARROCCHIALE', 'DIOCESANO', 'REGIONALE', 'NAZIONALE')),
    CONSTRAINT initiative_status_chk
        CHECK (objective_status IN ('DRAFT', 'APPROVED')),
    CONSTRAINT initiative_visibility_chk
        CHECK (visibility IN ('PRIVATO', 'PARROCCHIA', 'DIOCESI', 'REGIONE', 'PUBBLICO')),
    CONSTRAINT initiative_dates_chk
        CHECK (start_date <= end_date),
    CONSTRAINT initiative_level_target_chk CHECK (
        (level = 'PARROCCHIALE' AND parish_id IS NOT NULL AND diocese_id IS NULL     AND region_id IS NULL)
     OR (level = 'DIOCESANO'    AND parish_id IS NULL     AND diocese_id IS NOT NULL AND region_id IS NULL)
     OR (level = 'REGIONALE'    AND parish_id IS NULL     AND diocese_id IS NULL     AND region_id IS NOT NULL)
     OR (level = 'NAZIONALE'    AND parish_id IS NULL     AND diocese_id IS NULL     AND region_id IS NULL)
    )
);

CREATE INDEX idx_initiative_year       ON initiative(pastoral_year_id);
CREATE INDEX idx_initiative_level      ON initiative(level);
CREATE INDEX idx_initiative_parish     ON initiative(parish_id)  WHERE parish_id  IS NOT NULL;
CREATE INDEX idx_initiative_diocese    ON initiative(diocese_id) WHERE diocese_id IS NOT NULL;
CREATE INDEX idx_initiative_region     ON initiative(region_id)  WHERE region_id  IS NOT NULL;
CREATE INDEX idx_initiative_dates      ON initiative(start_date, end_date);
CREATE INDEX idx_initiative_visibility ON initiative(visibility);
CREATE INDEX idx_initiative_active     ON initiative(deleted_at) WHERE deleted_at IS NULL;

CREATE TRIGGER trg_initiative_updated_at
    BEFORE UPDATE ON initiative
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- initiative_participating_branch: which AC branches participate.
-- N:M between initiative and branch. At least one row per initiative
-- is required (enforced at service level - Bean Validation).
-- ---------------------------------------------------------
CREATE TABLE initiative_participating_branch (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    initiative_id  UUID NOT NULL REFERENCES initiative(id) ON DELETE CASCADE,
    branch_id      UUID NOT NULL REFERENCES branch(id)     ON DELETE RESTRICT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT initiative_participating_branch_uq UNIQUE (initiative_id, branch_id)
);

CREATE INDEX idx_init_branch_initiative ON initiative_participating_branch(initiative_id);
CREATE INDEX idx_init_branch_branch     ON initiative_participating_branch(branch_id);

-- ---------------------------------------------------------
-- initiative_day: one calendar day of an initiative.
-- A half-day initiative still has exactly one day row.
-- ---------------------------------------------------------
CREATE TABLE initiative_day (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    initiative_id     UUID NOT NULL REFERENCES initiative(id) ON DELETE CASCADE,
    day_date          DATE NOT NULL,
    objective         TEXT,
    objective_status  VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    order_index       INTEGER NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT initiative_day_status_chk CHECK (objective_status IN ('DRAFT', 'APPROVED')),
    CONSTRAINT initiative_day_uq UNIQUE (initiative_id, day_date)
);

CREATE INDEX idx_initiative_day_init ON initiative_day(initiative_id);

CREATE TRIGGER trg_initiative_day_updated_at
    BEFORE UPDATE ON initiative_day
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- initiative_activity: a scheduled activity within a day.
-- start_time / end_time are TIME (date comes from initiative_day.day_date).
-- ---------------------------------------------------------
CREATE TABLE initiative_activity (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    initiative_day_id   UUID NOT NULL REFERENCES initiative_day(id) ON DELETE CASCADE,
    title               VARCHAR(255) NOT NULL,
    objective           TEXT,
    objective_status    VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    description         TEXT,
    description_status  VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    start_time          TIME,
    end_time            TIME,
    order_index         INTEGER NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT initiative_activity_obj_chk  CHECK (objective_status   IN ('DRAFT', 'APPROVED')),
    CONSTRAINT initiative_activity_desc_chk CHECK (description_status IN ('DRAFT', 'APPROVED')),
    CONSTRAINT initiative_activity_time_chk
        CHECK (start_time IS NULL OR end_time IS NULL OR start_time < end_time)
);

CREATE INDEX idx_initiative_activity_day ON initiative_activity(initiative_day_id);

CREATE TRIGGER trg_initiative_activity_updated_at
    BEFORE UPDATE ON initiative_activity
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- initiative_resource: attachment/source on an activity.
-- Same shape as meeting_resource.
-- ---------------------------------------------------------
CREATE TABLE initiative_resource (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    initiative_activity_id  UUID NOT NULL REFERENCES initiative_activity(id) ON DELETE CASCADE,
    kind                    VARCHAR(16) NOT NULL,
    type                    VARCHAR(16) NOT NULL,
    file_id                 UUID REFERENCES stored_file(id) ON DELETE RESTRICT,
    url                     VARCHAR(2048),
    title                   VARCHAR(255),
    description             TEXT,
    created_by              UUID REFERENCES app_user(id) ON DELETE SET NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT initiative_resource_kind_chk CHECK (kind IN ('ATTACHMENT', 'SOURCE')),
    CONSTRAINT initiative_resource_type_chk CHECK (type IN ('FILE', 'LINK')),
    CONSTRAINT initiative_resource_payload_chk CHECK (
        (type = 'FILE' AND file_id IS NOT NULL AND url IS NULL)
     OR (type = 'LINK' AND url     IS NOT NULL AND file_id IS NULL)
    )
);

CREATE INDEX idx_initiative_resource_activity ON initiative_resource(initiative_activity_id);
CREATE INDEX idx_initiative_resource_kind     ON initiative_resource(kind);

CREATE TRIGGER trg_initiative_resource_updated_at
    BEFORE UPDATE ON initiative_resource
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- initiative_collaborator: users with EDITOR/VIEWER access on the whole initiative.
-- Scope is the initiative (not per day or activity).
-- ---------------------------------------------------------
CREATE TABLE initiative_collaborator (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    initiative_id  UUID NOT NULL REFERENCES initiative(id) ON DELETE CASCADE,
    user_id        UUID NOT NULL REFERENCES app_user(id)   ON DELETE CASCADE,
    access_role    VARCHAR(16) NOT NULL,
    invited_by     UUID REFERENCES app_user(id) ON DELETE SET NULL,
    accepted_at    TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT initiative_collaborator_role_chk CHECK (access_role IN ('EDITOR', 'VIEWER')),
    CONSTRAINT initiative_collaborator_uq UNIQUE (initiative_id, user_id)
);

CREATE INDEX idx_initiative_collaborator_user ON initiative_collaborator(user_id);

CREATE TRIGGER trg_initiative_collaborator_updated_at
    BEFORE UPDATE ON initiative_collaborator
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
