-- =========================================================
-- V6: change default visibility on meeting and initiative
--     from PRIVATO to PUBBLICO.
--
-- Rationale: most pastoral content is meant to be shareable so that
-- search/discovery across parishes can surface useful activities.
-- PRIVATO becomes an explicit opt-in. Setting any visibility level
-- is now allowed for any user (no role-level gating).
-- =========================================================

ALTER TABLE meeting    ALTER COLUMN visibility SET DEFAULT 'PUBBLICO';
ALTER TABLE initiative ALTER COLUMN visibility SET DEFAULT 'PUBBLICO';
