-- =========================================================
-- V3: formative path - module, meeting, resources, collaborators.
-- =========================================================

-- ---------------------------------------------------------
-- module: a sequence of meetings within a pastoral year for an ac_group.
-- Tied to a single ac_group so the formative path is differentiated by branch.
-- ---------------------------------------------------------
CREATE TABLE module (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pastoral_year_id    UUID NOT NULL REFERENCES pastoral_year(id) ON DELETE CASCADE,
    ac_group_id         UUID NOT NULL REFERENCES ac_group(id)      ON DELETE CASCADE,
    title               VARCHAR(255) NOT NULL,
    objective           TEXT,
    objective_status    VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    source              VARCHAR(16) NOT NULL DEFAULT 'CUSTOM',
    guide_objective_id  UUID REFERENCES extracted_objective(id) ON DELETE SET NULL,
    start_date          DATE,
    end_date            DATE,
    order_index         INTEGER NOT NULL DEFAULT 0,
    created_by          UUID REFERENCES app_user(id) ON DELETE SET NULL,
    deleted_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT module_status_chk CHECK (objective_status IN ('DRAFT', 'APPROVED')),
    CONSTRAINT module_source_chk CHECK (source IN ('GUIDE', 'CUSTOM')),
    CONSTRAINT module_dates_chk
        CHECK (start_date IS NULL OR end_date IS NULL OR start_date <= end_date)
);

CREATE INDEX idx_module_year   ON module(pastoral_year_id);
CREATE INDEX idx_module_group  ON module(ac_group_id);
CREATE INDEX idx_module_dates  ON module(start_date, end_date);
CREATE INDEX idx_module_active ON module(deleted_at) WHERE deleted_at IS NULL;

CREATE TRIGGER trg_module_updated_at
    BEFORE UPDATE ON module
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- meeting: a single formative meeting belonging to a module.
-- objective_status and activity_status are independent.
-- ---------------------------------------------------------
CREATE TABLE meeting (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    module_id             UUID NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    title                 VARCHAR(255) NOT NULL,
    objective             TEXT,
    objective_status      VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    gospel_passage        VARCHAR(128),
    gospel_text           TEXT,
    activity_description  TEXT,
    activity_status       VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    visibility            VARCHAR(16) NOT NULL DEFAULT 'PRIVATO',
    scheduled_at          TIMESTAMPTZ,
    duration_minutes      INTEGER CHECK (duration_minutes IS NULL OR duration_minutes > 0),
    created_by            UUID REFERENCES app_user(id) ON DELETE SET NULL,
    deleted_at            TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT meeting_objective_status_chk CHECK (objective_status IN ('DRAFT', 'APPROVED')),
    CONSTRAINT meeting_activity_status_chk  CHECK (activity_status  IN ('DRAFT', 'APPROVED')),
    CONSTRAINT meeting_visibility_chk
        CHECK (visibility IN ('PRIVATO', 'PARROCCHIA', 'DIOCESI', 'REGIONE', 'PUBBLICO'))
);

CREATE INDEX idx_meeting_module     ON meeting(module_id);
CREATE INDEX idx_meeting_scheduled  ON meeting(scheduled_at);
CREATE INDEX idx_meeting_visibility ON meeting(visibility);
CREATE INDEX idx_meeting_active     ON meeting(deleted_at) WHERE deleted_at IS NULL;

CREATE TRIGGER trg_meeting_updated_at
    BEFORE UPDATE ON meeting
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- meeting_resource: attachment or source linked to a meeting.
-- The `kind` discriminator separates teaching material (ATTACHMENT)
-- from preparation references (SOURCE).
-- ---------------------------------------------------------
CREATE TABLE meeting_resource (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id   UUID NOT NULL REFERENCES meeting(id) ON DELETE CASCADE,
    kind         VARCHAR(16) NOT NULL,
    type         VARCHAR(16) NOT NULL,
    file_id      UUID REFERENCES stored_file(id) ON DELETE RESTRICT,
    url          VARCHAR(2048),
    title        VARCHAR(255),
    description  TEXT,
    created_by   UUID REFERENCES app_user(id) ON DELETE SET NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT meeting_resource_kind_chk CHECK (kind IN ('ATTACHMENT', 'SOURCE')),
    CONSTRAINT meeting_resource_type_chk CHECK (type IN ('FILE', 'LINK')),
    CONSTRAINT meeting_resource_payload_chk CHECK (
        (type = 'FILE' AND file_id IS NOT NULL AND url IS NULL)
     OR (type = 'LINK' AND url     IS NOT NULL AND file_id IS NULL)
    )
);

CREATE INDEX idx_meeting_resource_meeting ON meeting_resource(meeting_id);
CREATE INDEX idx_meeting_resource_kind    ON meeting_resource(kind);

CREATE TRIGGER trg_meeting_resource_updated_at
    BEFORE UPDATE ON meeting_resource
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- meeting_collaborator: users with EDITOR/VIEWER access on a meeting.
-- ---------------------------------------------------------
CREATE TABLE meeting_collaborator (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id   UUID NOT NULL REFERENCES meeting(id)  ON DELETE CASCADE,
    user_id      UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    access_role  VARCHAR(16) NOT NULL,
    invited_by   UUID REFERENCES app_user(id) ON DELETE SET NULL,
    accepted_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT meeting_collaborator_role_chk CHECK (access_role IN ('EDITOR', 'VIEWER')),
    CONSTRAINT meeting_collaborator_uq UNIQUE (meeting_id, user_id)
);

CREATE INDEX idx_meeting_collaborator_user ON meeting_collaborator(user_id);

CREATE TRIGGER trg_meeting_collaborator_updated_at
    BEFORE UPDATE ON meeting_collaborator
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
