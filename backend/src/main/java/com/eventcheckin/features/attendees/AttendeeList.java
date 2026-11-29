package com.eventcheckin.features.attendees;

import java.util.List;

/**
 * The attendee table for one event, with the totals shown at the top.
 *
 * @param registered Confirmed + Checked in (what counts toward capacity)
 * @param checkedIn  Checked in
 */
public record AttendeeList(
        Long eventId,
        String eventTitle,
        String dateLabel,
        String timeLabel,
        int capacity,
        long registered,
        long checkedIn,
        List<AttendeeRow> attendees) {
}
