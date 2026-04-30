-- =========================================================
-- V1: organizational hierarchy, users & auth, file storage,
--     and the lookup table for AC age-group articulations.
-- =========================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ---------------------------------------------------------
-- Generic trigger function used to maintain `updated_at`
-- on every business table.
-- ---------------------------------------------------------
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ---------------------------------------------------------
-- branch: AC age-group articulation (lookup, seeded).
-- Three sectors (ACR, GIOVANI, ADULTI) span 9 articulations.
-- ---------------------------------------------------------
CREATE TABLE branch (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sector          VARCHAR(16) NOT NULL,
    code            VARCHAR(64) NOT NULL UNIQUE,
    label           VARCHAR(64) NOT NULL,
    age_min         SMALLINT,
    age_max         SMALLINT,
    display_order   SMALLINT NOT NULL,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT branch_sector_chk
        CHECK (sector IN ('ACR', 'GIOVANI', 'ADULTI')),
    CONSTRAINT branch_age_chk
        CHECK (age_min IS NULL OR age_max IS NULL OR age_min <= age_max)
);

CREATE TRIGGER trg_branch_updated_at
    BEFORE UPDATE ON branch
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

INSERT INTO branch (sector, code, label, age_min, age_max, display_order) VALUES
    ('ACR',     'ACR_PICCOLISSIMI',  'Piccolissimi',    0,    5, 1),
    ('ACR',     'ACR_6_8',           '6/8',             6,    8, 2),
    ('ACR',     'ACR_9_11',          '9/11',            9,   11, 3),
    ('ACR',     'ACR_12_14',         '12/14',          12,   14, 4),
    ('GIOVANI', 'ACG_GIOVANISSIMI',  'Giovanissimi',   14,   18, 5),
    ('GIOVANI', 'ACG_GIOVANI',       'Giovani',        19,   30, 6),
    ('ADULTI',  'AC_GIOVANI_ADULTI', 'Giovani Adulti', 30,   40, 7),
    ('ADULTI',  'AC_ADULTI',         'Adulti',         40,   65, 8),
    ('ADULTI',  'AC_ADULTISSIMI',    'Adultissimi',    65, NULL, 9);

-- ---------------------------------------------------------
-- region: AC regional delegations (16 in Italy).
-- ---------------------------------------------------------
CREATE TABLE region (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(128) NOT NULL UNIQUE,
    code        VARCHAR(32) UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TRIGGER trg_region_updated_at
    BEFORE UPDATE ON region
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- diocese: a Catholic diocese, member of a region.
-- ---------------------------------------------------------
CREATE TABLE diocese (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    region_id   UUID NOT NULL REFERENCES region(id) ON DELETE RESTRICT,
    name        VARCHAR(192) NOT NULL,
    code        VARCHAR(32) UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT diocese_name_uq UNIQUE (region_id, name)
);

CREATE INDEX idx_diocese_region ON diocese(region_id);

CREATE TRIGGER trg_diocese_updated_at
    BEFORE UPDATE ON diocese
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- parish: a parish in a diocese.
-- ---------------------------------------------------------
CREATE TABLE parish (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    diocese_id  UUID NOT NULL REFERENCES diocese(id) ON DELETE RESTRICT,
    name        VARCHAR(192) NOT NULL,
    city        VARCHAR(128),
    address     VARCHAR(256),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT parish_name_uq UNIQUE (diocese_id, name)
);

CREATE INDEX idx_parish_diocese ON parish(diocese_id);

CREATE TRIGGER trg_parish_updated_at
    BEFORE UPDATE ON parish
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- ac_group: an AC group within a parish, tied to a single branch.
-- ---------------------------------------------------------
CREATE TABLE ac_group (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parish_id   UUID NOT NULL REFERENCES parish(id) ON DELETE CASCADE,
    branch_id   UUID NOT NULL REFERENCES branch(id) ON DELETE RESTRICT,
    name        VARCHAR(192),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ac_group_parish ON ac_group(parish_id);
CREATE INDEX idx_ac_group_branch ON ac_group(branch_id);

CREATE TRIGGER trg_ac_group_updated_at
    BEFORE UPDATE ON ac_group
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- app_user: authenticated user.
-- ---------------------------------------------------------
CREATE TABLE app_user (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email              VARCHAR(255) NOT NULL UNIQUE,
    password_hash      VARCHAR(255) NOT NULL,
    first_name         VARCHAR(128),
    last_name          VARCHAR(128),
    phone              VARCHAR(32),
    email_verified_at  TIMESTAMPTZ,
    last_login_at      TIMESTAMPTZ,
    status             VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT app_user_status_chk
        CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DELETED'))
);

CREATE INDEX idx_app_user_status ON app_user(status);

CREATE TRIGGER trg_app_user_updated_at
    BEFORE UPDATE ON app_user
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- refresh_token: persistent refresh tokens. Only the hash is stored.
-- ---------------------------------------------------------
CREATE TABLE refresh_token (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    user_agent  VARCHAR(512),
    ip_address  INET,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_token_user ON refresh_token(user_id);
CREATE INDEX idx_refresh_token_expires ON refresh_token(expires_at);

-- ---------------------------------------------------------
-- user_role: a user's role at a given level/entity.
-- The level↔target mapping is enforced via CHECK.
-- An active assignment (revoked_at IS NULL) is unique per
-- (user, role, level, target).
-- ---------------------------------------------------------
CREATE TABLE user_role (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    role        VARCHAR(20) NOT NULL,
    level       VARCHAR(20) NOT NULL,
    parish_id   UUID REFERENCES parish(id)  ON DELETE CASCADE,
    diocese_id  UUID REFERENCES diocese(id) ON DELETE CASCADE,
    region_id   UUID REFERENCES region(id)  ON DELETE CASCADE,
    granted_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT user_role_role_chk
        CHECK (role IN ('EDUCATORE', 'RESPONSABILE', 'ANIMATORE', 'SIMPATIZZANTE')),
    CONSTRAINT user_role_level_chk
        CHECK (level IN ('PARROCCHIALE', 'DIOCESANO', 'REGIONALE', 'NAZIONALE')),
    CONSTRAINT user_role_level_target_chk CHECK (
        (level = 'PARROCCHIALE' AND parish_id IS NOT NULL AND diocese_id IS NULL     AND region_id IS NULL)
     OR (level = 'DIOCESANO'    AND parish_id IS NULL     AND diocese_id IS NOT NULL AND region_id IS NULL)
     OR (level = 'REGIONALE'    AND parish_id IS NULL     AND diocese_id IS NULL     AND region_id IS NOT NULL)
     OR (level = 'NAZIONALE'    AND parish_id IS NULL     AND diocese_id IS NULL     AND region_id IS NULL)
    )
);

CREATE INDEX idx_user_role_user    ON user_role(user_id);
CREATE INDEX idx_user_role_parish  ON user_role(parish_id)  WHERE parish_id  IS NOT NULL;
CREATE INDEX idx_user_role_diocese ON user_role(diocese_id) WHERE diocese_id IS NOT NULL;
CREATE INDEX idx_user_role_region  ON user_role(region_id)  WHERE region_id  IS NOT NULL;

-- A user cannot hold the same active assignment twice.
-- COALESCE turns NULL targets into a sentinel UUID so the index is total.
CREATE UNIQUE INDEX uq_user_role_active
    ON user_role (
        user_id,
        role,
        level,
        COALESCE(parish_id,  '00000000-0000-0000-0000-000000000000'::UUID),
        COALESCE(diocese_id, '00000000-0000-0000-0000-000000000000'::UUID),
        COALESCE(region_id,  '00000000-0000-0000-0000-000000000000'::UUID)
    )
    WHERE revoked_at IS NULL;

CREATE TRIGGER trg_user_role_updated_at
    BEFORE UPDATE ON user_role
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------
-- stored_file: metadata for binaries kept in object storage.
-- The bytes live in S3-compatible storage; the BE mediates
-- upload/download. The FE never accesses the bucket directly.
-- ---------------------------------------------------------
CREATE TABLE stored_file (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    original_filename  VARCHAR(512) NOT NULL,
    mime_type          VARCHAR(127) NOT NULL,
    size_bytes         BIGINT NOT NULL CHECK (size_bytes >= 0),
    storage_key        VARCHAR(512) NOT NULL UNIQUE,
    checksum_sha256    VARCHAR(64),
    uploaded_by        UUID REFERENCES app_user(id) ON DELETE SET NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_stored_file_uploader ON stored_file(uploaded_by);

CREATE TRIGGER trg_stored_file_updated_at
    BEFORE UPDATE ON stored_file
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
