package com.acplatform.common.enums;

/**
 * Content visibility for meetings, initiatives and corpus entries.
 *
 * <p>Note: this is the <strong>content</strong> axis of the two-axis
 * visibility model - it answers "who sees the full details (objective,
 * activity)?". The <strong>scope</strong> axis (who sees the record
 * exists at all on a calendar) is expressed by the record's
 * {@code level} + entity FK plus the {@code published_at} flag.</p>
 */
public enum Visibility {

    /**
     * Anyone in scope (level + entity) sees full details.
     */
    PUBBLICO,

    /**
     * Only creator and explicit collaborators see full details.
     * Other users in scope still see the record exists (title, date,
     * optional description, optional poster) but not the objective
     * or activity body.
     */
    RISERVATO
}
