package com.eventcheckin.features.events;

public enum EventStatus {
    /** Being prepared by staff; hidden from attendees. */
    DRAFT,
    /** Visible to attendees and open for registration. */
    PUBLISHED,
    /** Still visible to staff, but no longer accepts registrations. */
    CLOSED
}
