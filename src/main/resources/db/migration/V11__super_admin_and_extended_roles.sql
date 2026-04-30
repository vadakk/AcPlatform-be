-- =========================================================
-- V11: super-admin flag + AMMINISTRATORE / MEMBRO roles.
--
-- `app_user.is_super_admin`: meta-permission outside the AC organizational
-- hierarchy. Used by the entity_proposal moderation flow (V12) - super
-- admins approve/reject new parishes, dioceses, regions submitted by
-- regular users.
--
-- The `user_role.role` enum gains:
--   - AMMINISTRATORE: administrative role (manages members and roles
--     within an entity at a given level). It is NOT a creation right
--     for meetings/initiatives - that authority is carried by the
--     pastoral roles (RESPONSABILE / EDUCATORE / ANIMATORE).
--   - MEMBRO: baseline membership ("socio") - the default role assigned
--     when a user registers to a parish/diocese/region. Confers calendar
--     read access in scope but no organizing rights.
-- =========================================================

ALTER TABLE app_user
    ADD COLUMN is_super_admin BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_app_user_super_admin
    ON app_user(is_super_admin) WHERE is_super_admin = TRUE;

ALTER TABLE user_role DROP CONSTRAINT user_role_role_chk;

ALTER TABLE user_role ADD CONSTRAINT user_role_role_chk
    CHECK (role IN (
        'EDUCATORE',
        'RESPONSABILE',
        'ANIMATORE',
        'SIMPATIZZANTE',
        'AMMINISTRATORE',
        'MEMBRO'
    ));
