package com.eventcheckin.features.checkin;

/**
 * The one result the door screen shows. Colour is decided by the screen,
 * but every result also has its own text, so colour is never the only signal.
 */
public enum CheckInOutcome {
    /** Green: valid Confirmed ticket, now checked in. */
    CHECKED_IN,
    /** Yellow: this ticket was already checked in (shows the first time). */
    ALREADY_CHECKED_IN,
    /** Red: on the waitlist, not confirmed (Level 2). */
    WAITLISTED,
    /** Red: the registration was cancelled (Level 2). */
    CANCELLED,
    /** Red: the code does not exist, or belongs to a different event. */
    INVALID,
    /** Red: check-in only works on the event day. */
    NOT_EVENT_DAY
}
