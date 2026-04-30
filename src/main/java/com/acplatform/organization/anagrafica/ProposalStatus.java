package com.acplatform.organization.anagrafica;

/**
 * Lifecycle state of an {@link EntityProposal}.
 */
public enum ProposalStatus {

    /** Awaiting super-admin review. */
    PENDING,

    /** Approved and applied to the anagrafica. */
    APPROVED,

    /** Rejected; {@code reviewNote} should explain why. */
    REJECTED
}
