package com.eventcheckin.features.checkin;

/**
 * What the door screen shows after a scan, plus the live counter.
 *
 * @param attendeeName only for tickets of this event (never for INVALID)
 * @param checkedInAt  "Tue, Nov 24, 2026 · 6:05 PM" for CHECKED_IN and ALREADY_CHECKED_IN
 */
public record CheckInResult(
        CheckInOutcome outcome,
        String message,
        String ticketCode,
        String attendeeName,
        String checkedInAt,
        long checkedInCount,
        long registeredCount) {
}
