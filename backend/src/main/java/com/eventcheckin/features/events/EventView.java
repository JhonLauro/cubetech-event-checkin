package com.eventcheckin.features.events;

import java.time.Instant;
import java.time.OffsetDateTime;

import com.eventcheckin.shared.time.CebuTime;

/**
 * An event as attendees see it. Times are sent both as ISO values in +08:00
 * and as ready-to-show Cebu labels.
 */
public record EventView(
        Long id,
        String title,
        String description,
        String venue,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        String dateLabel,
        String timeLabel,
        int capacity,
        long spotsTaken,
        long spotsLeft,
        Availability availability,
        boolean canRegister,
        boolean canJoinWaitlist) {

    static EventView of(Event event, long spotsTaken, Instant now) {
        Availability availability = Availability.of(event, spotsTaken, now);
        return new EventView(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getVenue(),
                CebuTime.toOffset(event.getStartsAt()),
                CebuTime.toOffset(event.getEndsAt()),
                CebuTime.dateLabel(event.getStartsAt()),
                CebuTime.timeLabel(event.getStartsAt()) + " – " + CebuTime.timeLabel(event.getEndsAt()),
                event.getCapacity(),
                spotsTaken,
                Math.max(0, event.getCapacity() - spotsTaken),
                availability,
                availability == Availability.OPEN,
                availability == Availability.FULL);
    }
}
