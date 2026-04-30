package com.acplatform.common.enums;

/**
 * Per-occurrence deviation from the recurrence pattern.
 */
public enum OverrideKind {

    /** This occurrence is skipped (e.g. parish patron's day, Christmas break). */
    CANCELLED,

    /** This occurrence is moved to a different date and/or time. */
    RESCHEDULED,

    /**
     * Forces the occurrence to happen on a date that the holiday
     * calendar would normally skip (e.g. an educator wants the meeting
     * on August 15th anyway).
     */
    KEEP_DESPITE_HOLIDAY
}
