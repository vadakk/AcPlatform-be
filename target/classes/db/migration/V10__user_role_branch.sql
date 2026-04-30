-- =========================================================
-- V10: user_role.branch_id (nullable).
--
-- Allows expressing role qualifications like
-- "responsabile diocesano giovani della diocesi Cosenza-Bisignano"
--   = (RESPONSABILE, DIOCESANO, diocese_id=cs-bs, branch_id=ACG_GIOVANI)
--
-- A NULL branch_id means the role is "omnicomprensivo" (covers all
-- branches), e.g. an AMMINISTRATORE PARROCCHIALE manages all groups
-- in their parish regardless of branch.
--
-- The active-assignment unique index is rebuilt to include branch_id
-- so two assignments differing only by branch are recognised as distinct.
-- =========================================================

ALTER TABLE user_role
    ADD COLUMN branch_id UUID REFERENCES branch(id) ON DELETE RESTRICT;

CREATE INDEX idx_user_role_branch ON user_role(branch_id) WHERE branch_id IS NOT NULL;

DROP INDEX uq_user_role_active;

CREATE UNIQUE INDEX uq_user_role_active
    ON user_role (
        user_id,
        role,
        level,
        COALESCE(parish_id,  '00000000-0000-0000-0000-000000000000'::UUID),
        COALESCE(diocese_id, '00000000-0000-0000-0000-000000000000'::UUID),
        COALESCE(region_id,  '00000000-0000-0000-0000-000000000000'::UUID),
        COALESCE(branch_id,  '00000000-0000-0000-0000-000000000000'::UUID)
    )
    WHERE revoked_at IS NULL;
