-- =========================================================
-- V7: rename PRIVATO -> RISERVATO across all visibility columns.
--
-- Rationale: in the new two-axis visibility model "PRIVATO" was an
-- ambiguous overload (both "scoped to the parish" and "draft visible
-- to creator only"). RISERVATO clearly means the latter: only creator
-- and explicit collaborators see the content details.
--
-- The reduction of visibility to {PUBBLICO, RISERVATO} happens in V8;
-- this migration only renames the value while keeping the legacy
-- PARROCCHIA/DIOCESI/REGIONE/PUBBLICO bucket so the database stays
-- valid between migrations.
-- =========================================================

-- meeting -------------------------------------------------------------
ALTER TABLE meeting DROP CONSTRAINT meeting_visibility_chk;

UPDATE meeting SET visibility = 'RISERVATO' WHERE visibility = 'PRIVATO';

ALTER TABLE meeting ADD CONSTRAINT meeting_visibility_chk
    CHECK (visibility IN ('RISERVATO', 'PARROCCHIA', 'DIOCESI', 'REGIONE', 'PUBBLICO'));

-- initiative ----------------------------------------------------------
ALTER TABLE initiative DROP CONSTRAINT initiative_visibility_chk;

UPDATE initiative SET visibility = 'RISERVATO' WHERE visibility = 'PRIVATO';

ALTER TABLE initiative ADD CONSTRAINT initiative_visibility_chk
    CHECK (visibility IN ('RISERVATO', 'PARROCCHIA', 'DIOCESI', 'REGIONE', 'PUBBLICO'));

-- corpus_entry --------------------------------------------------------
ALTER TABLE corpus_entry DROP CONSTRAINT corpus_entry_visibility_chk;

UPDATE corpus_entry SET visibility = 'RISERVATO' WHERE visibility = 'PRIVATO';

ALTER TABLE corpus_entry ADD CONSTRAINT corpus_entry_visibility_chk
    CHECK (visibility IN ('RISERVATO', 'PARROCCHIA', 'DIOCESI', 'REGIONE', 'PUBBLICO'));
