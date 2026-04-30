-- =========================================================
-- V12: entity_proposal - crowd-submitted edits to the
--      parish/diocese/region anagrafica with admin moderation.
--
-- Any authenticated user can submit a proposal to:
--   - CREATE a new parish/diocese/region (e.g. "my parish doesn't exist")
--   - UPDATE an existing record (e.g. fix a name typo, address, code)
--   - DELETE an existing record (rare; e.g. a duplicate)
--
-- Super-admins (app_user.is_super_admin = TRUE) review and either
-- APPROVE or REJECT. On APPROVAL the service layer applies the change
-- and, for CREATE proposals, optionally promotes the proposer to
-- AMMINISTRATORE of the newly created entity (policy decided at
-- service level, not enforced by SQL).
--
-- Payload is JSONB: stores the proposed values for CREATE/UPDATE.
-- For DELETE the payload may carry a justification or be empty.
-- =========================================================

CREATE TABLE entity_proposal (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    proposed_by   UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    entity_type   VARCHAR(16) NOT NULL,
    operation     VARCHAR(16) NOT NULL,
    target_id     UUID,
    payload       JSONB NOT NULL,
    status        VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    review_note   TEXT,
    reviewed_by   UUID REFERENCES app_user(id) ON DELETE SET NULL,
    reviewed_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT entity_proposal_type_chk
        CHECK (entity_type IN ('PARISH', 'DIOCESE', 'REGION')),
    CONSTRAINT entity_proposal_op_chk
        CHECK (operation IN ('CREATE', 'UPDATE', 'DELETE')),
    CONSTRAINT entity_proposal_status_chk
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),

    -- target_id MUST be NULL for CREATE (no record yet) and NOT NULL
    -- for UPDATE/DELETE.
    CONSTRAINT entity_proposal_target_chk CHECK (
           (operation = 'CREATE'                    AND target_id IS NULL)
        OR (operation IN ('UPDATE', 'DELETE')       AND target_id IS NOT NULL)
    ),

    -- Reviewed proposals must record who reviewed and when.
    CONSTRAINT entity_proposal_review_chk CHECK (
           (status = 'PENDING'                                                   AND reviewed_by IS NULL AND reviewed_at IS NULL)
        OR (status IN ('APPROVED', 'REJECTED') AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)
    )
);

CREATE INDEX idx_entity_proposal_pending
    ON entity_proposal(status) WHERE status = 'PENDING';
CREATE INDEX idx_entity_proposal_proposer
    ON entity_proposal(proposed_by);
CREATE INDEX idx_entity_proposal_target
    ON entity_proposal(entity_type, target_id) WHERE target_id IS NOT NULL;

CREATE TRIGGER trg_entity_proposal_updated_at
    BEFORE UPDATE ON entity_proposal
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
