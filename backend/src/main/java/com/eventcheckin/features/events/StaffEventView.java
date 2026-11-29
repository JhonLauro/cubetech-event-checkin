package com.eventcheckin.features.events;

import java.time.Instant;
import java.time.ZonedDateTime;

import com.eventcheckin.shared.config.TimeConfig;
import com.eventcheckin.shared.time.CebuTime;

/**
 * An event as staff see it: dashboard counts plus the raw values the edit form needs.
 *
 * @param registered Confirmed + Checked in (counts toward capacity)
 * @param noShows    Confirmed but not checked in; only shown once the event has started, else null
 */
public record StaffEventView(
        Long id,
        String title,
        String description,
        String venue,
        EventStatus status,
        String date,
        String startTime,
        String endTime,
        String dateLabel,
        String timeLabel,
        boolean today,
        boolean started,
        boolean ended,
        int capacity,
        long registered,
        long checkedIn,
        long waitlisted,
        long cancelled,
        Long noShows) {

    /** Per-status registration counts for one event. */
    public record Counts(long confirmed, long checkedIn, long waitlisted, long cancelled) {
        public static final Counts NONE = new Counts(0, 0, 0, 0);
    }

    static StaffEventView of(Event event, Counts counts, Instant now) {
        ZonedDateTime start = event.getStartsAt().atZone(TimeConfig.CEBU);
        ZonedDateTime end = event.getEndsAt().atZone(TimeConfig.CEBU);
        boolean started = !event.getStartsAt().isAfter(now);
        return new StaffEventView(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getVenue(),
                event.getStatus(),
                start.toLocalDate().toString(),
                start.toLocalTime().toString(),
                end.toLocalTime().toString(),
                CebuTime.dateLabel(event.getStartsAt()),
                CebuTime.timeLabel(event.getStartsAt()) + " – " + CebuTime.timeLabel(event.getEndsAt()),
                start.toLocalDate().equals(now.atZone(TimeConfig.CEBU).toLocalDate()),
                started,
                event.hasEnded(now),
                event.getCapacity(),
                counts.confirmed() + counts.checkedIn(),
                counts.checkedIn(),
                counts.waitlisted(),
                counts.cancelled(),
                started ? counts.confirmed() : null);
    }
}
