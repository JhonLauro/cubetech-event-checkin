package com.eventcheckin.features.events;

import java.time.Instant;

/** What an attendee sees for an event, and whether the Register button is enabled. */
public enum Availability {
    /** Has spots left and accepts registrations. */
    OPEN,
    /** No spots left. Register is disabled. */
    FULL,
    /** The event's end time has passed. */
    ENDED,
    /** Staff closed registration. */
    CLOSED;

    static Availability of(Event event, long spotsTaken, Instant now) {
        if (event.hasEnded(now)) {
            return ENDED;
        }
        if (event.getStatus() == EventStatus.CLOSED) {
            return CLOSED;
        }
        return spotsTaken >= event.getCapacity() ? FULL : OPEN;
    }
}
