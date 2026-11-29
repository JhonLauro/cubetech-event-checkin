package com.eventcheckin.features.attendees;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventRepository;
import com.eventcheckin.features.registration.Registration;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.shared.error.NotFoundException;
import com.eventcheckin.shared.time.CebuTime;

/** Staff only (under /api/staff): everyone registered for one event, with totals. */
@RestController
public class AttendeeController {

    private final EventRepository events;
    private final RegistrationRepository registrations;

    public AttendeeController(EventRepository events, RegistrationRepository registrations) {
        this.events = events;
        this.registrations = registrations;
    }

    @GetMapping("/api/staff/events/{eventId}/attendees")
    @Transactional(readOnly = true)
    public AttendeeList list(@PathVariable Long eventId) {
        Event event = events.findById(eventId).orElseThrow(() -> new NotFoundException("Event not found."));
        List<Registration> all = registrations.findByEventIdOrderByRegisteredAtAscIdAsc(eventId);

        // Totals are counted from the same rows the table shows, so they always match.
        long registered = all.stream()
                .filter(r -> RegistrationStatus.COUNTS_TOWARD_CAPACITY.contains(r.getStatus())).count();
        long checkedIn = all.stream().filter(r -> r.getStatus() == RegistrationStatus.CHECKED_IN).count();

        return new AttendeeList(
                event.getId(),
                event.getTitle(),
                CebuTime.dateLabel(event.getStartsAt()),
                CebuTime.timeLabel(event.getStartsAt()) + " – " + CebuTime.timeLabel(event.getEndsAt()),
                event.getCapacity(),
                registered,
                checkedIn,
                all.stream().map(AttendeeRow::of).toList());
    }
}
