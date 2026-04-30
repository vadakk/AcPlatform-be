package com.acplatform.organization.anagrafica;

/**
 * Kind of mutation an {@link EntityProposal} requests.
 */
public enum ProposalOperation {

    /** Add a brand new entity (target_id is null). */
    CREATE,

    /** Modify an existing entity's fields (target_id required). */
    UPDATE,

    /** Remove an existing entity (target_id required, payload may be empty). */
    DELETE
}
