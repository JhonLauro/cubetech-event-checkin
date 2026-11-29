package com.eventcheckin.features.tickets;

import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.registration.Registration;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.shared.time.CebuTime;

/**
 * What an attendee sees on their ticket page. Only ever returned to the person who
 * registered or who knows both the ticket code and the matching email.
 *
 * @param waitlistPosition 1-based place on the waitlist, or null when not waitlisted
 */
public record TicketView(
        String ticketCode,
        RegistrationStatus status,
        Integer waitlistPosition,
        String attendeeName,
        Long eventId,
        String eventTitle,
        String venue,
        String dateLabel,
        String timeLabel) {

    public static TicketView of(Registration registration, Event event, Integer waitlistPosition) {
        return new TicketView(
                registration.getTicketCode(),
                registration.getStatus(),
                registration.getStatus() == RegistrationStatus.WAITLISTED ? waitlistPosition : null,
                registration.getFullName(),
                event.getId(),
                event.getTitle(),
                event.getVenue(),
                CebuTime.dateLabel(event.getStartsAt()),
                CebuTime.timeLabel(event.getStartsAt()) + " – " + CebuTime.timeLabel(event.getEndsAt()));
    }
}
