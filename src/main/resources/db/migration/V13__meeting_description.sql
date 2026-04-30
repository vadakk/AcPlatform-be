-- V13: add optional description column to meeting.
-- This public-facing field carries a brief summary visible to all calendar
-- readers even when the meeting is RISERVATO (unlike objective/activity_description).
ALTER TABLE meeting ADD COLUMN description TEXT;
