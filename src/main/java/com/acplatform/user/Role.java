package com.acplatform.user;

/**
 * AC role types held by a user. Combined with a {@link com.acplatform.common.enums.Level}
 * (and a target entity, optionally a branch) via the user_role table.
 *
 * <p>Authorization implications:</p>
 * <ul>
 *   <li>{@link #RESPONSABILE}, {@link #EDUCATORE}, {@link #ANIMATORE}
 *       can <em>create</em> meetings/initiatives at their level.</li>
 *   <li>{@link #AMMINISTRATORE} is a management role: it administers
 *       members and role assignments within an entity, but does not
 *       grant the right to create meetings/initiatives by itself.</li>
 *   <li>{@link #SIMPATIZZANTE} and {@link #MEMBRO} are read-only on
 *       the calendar; they cannot create.</li>
 * </ul>
 */
public enum Role {

    /** Baseline membership ("socio") - the default on parish registration. */
    MEMBRO,

    /** Sympathiser / friend of AC, attends some activities without full membership. */
    SIMPATIZZANTE,

    /** Educator: organises and runs formative activities. */
    EDUCATORE,

    /** Animator: assistant to the educator. */
    ANIMATORE,

    /** Responsible: leads a group / sector / level. */
    RESPONSABILE,

    /**
     * Administrator at a given level/entity: manages members and
     * role assignments. Distinct from the system-level super-admin
     * (which is a flag on app_user, not a role).
     */
    AMMINISTRATORE
}
