package com.acplatform.common.enums;

/**
 * Recurrence pattern for a meeting series.
 * The actual occurrences are computed at calendar-render time by
 * expanding the pattern between the meeting's first scheduled date
 * and {@code recurrence_until}, skipping Italian civil holidays
 * (unless an override forces the occurrence to be kept).
 */
public enum Recurrence {

    /** Single, non-recurring meeting. */
    UNA_TANTUM,

    /** Same weekday, every week. */
    SETTIMANALE,

    /** Same weekday, every two weeks. */
    QUINDICINALE,

    /** Same day-of-month, every month. */
    MENSILE
}
