-- =========================================================
-- V8: meeting upgrade for the two-axis visibility model.
--
-- Changes on `meeting`:
--   - explicit `level` (PARROCCHIALE/DIOCESANO/REGIONALE/NAZIONALE) like initiative
--   - polymorphic FK parish_id/diocese_id/region_id matching the level
--   - `module_id` becomes nullable (only PARROCCHIAL meetings can have one)
--   - `published_at` timestamp: NULL = draft, NOT NULL = appears on calendars
--   - `recurrence` (UNA_TANTUM/SETTIMANALE/QUINDICINALE/MENSILE) + `recurrence_until`
--   - `visibility` reduced to {PUBBLICO, RISERVATO}; legacy
--     PARROCCHIA/DIOCESI/REGIONE values are folded into PUBBLICO
--     (the audience scope is now expressed by `level`+entity FK).
--
-- Same visibility reduction applied to `initiative` and `corpus_entry`.
-- `initiative` also gets a `published_at` so drafts can stay invisible
-- on calendars until the organizer is ready.
-- =========================================================

-- ---------------------------------------------------------------------
-- meeting: new columns
-- ---------------------------------------------------------------------
ALTER TABLE meeting ADD COLUMN level             VARCHAR(20);
ALTER TABLE meeting ADD COLUMN parish_id         UUID REFERENCES parish(id)  ON DELETE CASCADE;
ALTER TABLE meeting ADD COLUMN diocese_id        UUID REFERENCES diocese(id) ON DELETE CASCADE;
ALTER TABLE meeting ADD COLUMN region_id         UUID REFERENCES region(id)  ON DELETE CASCADE;
ALTER TABLE meeting ADD COLUMN published_at      TIMESTAMPTZ;
ALTER TABLE meeting ADD COLUMN recurrence        VARCHAR(16) NOT NULL DEFAULT 'UNA_TANTUM';
ALTER TABLE meeting ADD COLUMN recurrence_until  DATE;

-- Backfill: every pre-existing meeting was parochial (it required a module).
-- Derive the parish from the module's ac_group. If somehow a meeting has a
-- NULL module (it shouldn't, given the previous NOT NULL), we leave it
-- unset and the NOT NULL coming next will fail loudly - data fix needed.
UPDATE meeting m
   SET level     = 'PARROCCHIALE',
       parish_id = ag.parish_id
  FROM module mod
  JOIN ac_group ag ON ag.id = mod.ac_group_id
 WHERE m.module_id = mod.id;

-- Lock down level after backfill.
ALTER TABLE meeting ALTER COLUMN level SET NOT NULL;

-- module_id is no longer mandatory (diocesan/regional/national meetings
-- have no module).
ALTER TABLE meeting ALTER COLUMN module_id DROP NOT NULL;

-- Domain CHECKs.
ALTER TABLE meeting ADD CONSTRAINT meeting_level_chk
    CHECK (level IN ('PARROCCHIALE', 'DIOCESANO', 'REGIONALE', 'NAZIONALE'));

ALTER TABLE meeting ADD CONSTRAINT meeting_recurrence_chk
    CHECK (recurrence IN ('UNA_TANTUM', 'SETTIMANALE', 'QUINDICINALE', 'MENSILE'));

ALTER TABLE meeting ADD CONSTRAINT meeting_level_target_chk CHECK (
    (level = 'PARROCCHIALE' AND parish_id IS NOT NULL AND diocese_id IS NULL     AND region_id IS NULL)
 OR (level = 'DIOCESANO'    AND parish_id IS NULL     AND diocese_id IS NOT NULL AND region_id IS NULL)
 OR (level = 'REGIONALE'    AND parish_id IS NULL     AND diocese_id IS NULL     AND region_id IS NOT NULL)
 OR (level = 'NAZIONALE'    AND parish_id IS NULL     AND diocese_id IS NULL     AND region_id IS NULL)
);

-- A non-parochial meeting cannot belong to a (parochial) module.
ALTER TABLE meeting ADD CONSTRAINT meeting_module_level_chk
    CHECK (module_id IS NULL OR level = 'PARROCCHIALE');

-- A recurrent meeting must specify the end of its series.
-- (UNA_TANTUM ignores recurrence_until; the others require it.)
ALTER TABLE meeting ADD CONSTRAINT meeting_recurrence_until_chk CHECK (
       recurrence = 'UNA_TANTUM'
    OR recurrence_until IS NOT NULL
);

-- Indexes for the polymorphic FKs and the calendar query.
CREATE INDEX idx_meeting_level     ON meeting(level);
CREATE INDEX idx_meeting_parish    ON meeting(parish_id)    WHERE parish_id    IS NOT NULL;
CREATE INDEX idx_meeting_diocese   ON meeting(diocese_id)   WHERE diocese_id   IS NOT NULL;
CREATE INDEX idx_meeting_region    ON meeting(region_id)    WHERE region_id    IS NOT NULL;
CREATE INDEX idx_meeting_published ON meeting(published_at) WHERE published_at IS NOT NULL;

-- ---------------------------------------------------------------------
-- meeting: reduce visibility to {PUBBLICO, RISERVATO}
-- ---------------------------------------------------------------------
ALTER TABLE meeting DROP CONSTRAINT meeting_visibility_chk;

UPDATE meeting
   SET visibility = 'PUBBLICO'
 WHERE visibility IN ('PARROCCHIA', 'DIOCESI', 'REGIONE');

ALTER TABLE meeting ADD CONSTRAINT meeting_visibility_chk
    CHECK (visibility IN ('PUBBLICO', 'RISERVATO'));

-- ---------------------------------------------------------------------
-- initiative: gets published_at; visibility shrunk to 2 values.
-- ---------------------------------------------------------------------
ALTER TABLE initiative ADD COLUMN published_at TIMESTAMPTZ;
CREATE INDEX idx_initiative_published ON initiative(published_at) WHERE published_at IS NOT NULL;

ALTER TABLE initiative DROP CONSTRAINT initiative_visibility_chk;

UPDATE initiative
   SET visibility = 'PUBBLICO'
 WHERE visibility IN ('PARROCCHIA', 'DIOCESI', 'REGIONE');

ALTER TABLE initiative ADD CONSTRAINT initiative_visibility_chk
    CHECK (visibility IN ('PUBBLICO', 'RISERVATO'));

-- ---------------------------------------------------------------------
-- corpus_entry: visibility shrunk to 2 values (mirrors source semantics).
-- ---------------------------------------------------------------------
ALTER TABLE corpus_entry DROP CONSTRAINT corpus_entry_visibility_chk;

UPDATE corpus_entry
   SET visibility = 'PUBBLICO'
 WHERE visibility IN ('PARROCCHIA', 'DIOCESI', 'REGIONE');

ALTER TABLE corpus_entry ADD CONSTRAINT corpus_entry_visibility_chk
    CHECK (visibility IN ('PUBBLICO', 'RISERVATO'));
