-- =========================================================
-- V14: Restructure initiatives
--
-- An initiative is an aggregator of:
--   (a) full meetings  — linked via meeting.initiative_id
--   (b) simple slots   — lightweight items (meals, mass, etc.)
--       stored in initiative_slot
--
-- Meetings owned by an initiative (initiative_id IS NOT NULL):
--   - do NOT appear on the parish/diocesan/... calendar
--   - do NOT belong to a module (module_id must be NULL — enforced at service level)
--
-- initiative_slot items appear only inside the initiative schedule,
-- never on the general calendar.
--
-- Removes the old initiative_day / initiative_activity / initiative_resource
-- tables that are superseded by this model.
-- =========================================================

-- 1. Add description to initiative
ALTER TABLE initiative ADD COLUMN description TEXT;

-- 2. Link meetings to an initiative (nullable — NULL = standalone meeting)
ALTER TABLE meeting
    ADD COLUMN initiative_id UUID REFERENCES initiative(id) ON DELETE SET NULL;

CREATE INDEX idx_meeting_initiative
    ON meeting(initiative_id)
    WHERE initiative_id IS NOT NULL;

-- 3. Lightweight slot table for non-meeting items
CREATE TABLE initiative_slot (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    initiative_id  UUID         NOT NULL REFERENCES initiative(id) ON DELETE CASCADE,
    title          VARCHAR(256) NOT NULL,
    day_date       DATE         NOT NULL,
    start_time     TIME         NOT NULL,
    end_time       TIME,
    order_index    SMALLINT     NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_initiative_slot_initiative
    ON initiative_slot(initiative_id, day_date, start_time);

CREATE TRIGGER trg_initiative_slot_updated_at
    BEFORE UPDATE ON initiative_slot
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- 4. Drop superseded tables (order matters: child before parent)
DROP TABLE IF EXISTS initiative_resource;
DROP TABLE IF EXISTS initiative_activity;
DROP TABLE IF EXISTS initiative_day;
