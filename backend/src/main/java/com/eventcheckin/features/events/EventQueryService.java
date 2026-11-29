package com.eventcheckin.features.events;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.shared.error.NotFoundException;

/** Read side of events for attendees: only Published and Closed events are visible. */
@Service
@Transactional(readOnly = true)
public class EventQueryService {

    static final Set<EventStatus> VISIBLE_TO_ATTENDEES = EnumSet.of(EventStatus.PUBLISHED, EventStatus.CLOSED);

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final Clock clock;

    public EventQueryService(EventRepository events, RegistrationRepository registrations, Clock clock) {
        this.events = events;
        this.registrations = registrations;
        this.clock = clock;
    }

    /** Upcoming events first (soonest first), then ended events marked ENDED (most recent first). */
    public List<EventView> listForAttendees() {
        Instant now = clock.instant();
        List<Event> visible = events.findByStatusInOrderByStartsAtAsc(VISIBLE_TO_ATTENDEES);
        Map<Long, Long> taken = spotsTaken(visible);

        Comparator<EventView> upcomingFirst = Comparator
                .comparing((EventView view) -> view.availability() == Availability.ENDED)
                .thenComparing((a, b) -> a.availability() == Availability.ENDED
                        ? b.startsAt().compareTo(a.startsAt())
                        : a.startsAt().compareTo(b.startsAt()));

        return visible.stream()
                .map(event -> EventView.of(event, taken.getOrDefault(event.getId(), 0L), now))
                .sorted(upcomingFirst)
                .toList();
    }

    public EventView getForAttendee(Long id) {
        Event event = events.findById(id)
                .filter(found -> VISIBLE_TO_ATTENDEES.contains(found.getStatus()))
                .orElseThrow(() -> new NotFoundException("Event not found."));
        long taken = registrations.countByEventIdAndStatusIn(id, RegistrationStatus.COUNTS_TOWARD_CAPACITY);
        return EventView.of(event, taken, clock.instant());
    }

    private Map<Long, Long> spotsTaken(List<Event> list) {
        if (list.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = list.stream().map(Event::getId).toList();
        return registrations.countByEventIds(ids, RegistrationStatus.COUNTS_TOWARD_CAPACITY).stream()
                .collect(Collectors.toMap(RegistrationRepository.EventCount::getEventId,
                        RegistrationRepository.EventCount::getTaken));
    }
}
