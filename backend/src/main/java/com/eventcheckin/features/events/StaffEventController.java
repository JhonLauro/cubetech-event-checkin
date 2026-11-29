package com.eventcheckin.features.events;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.eventcheckin.features.auth.StaffPrincipal;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.shared.error.NotFoundException;

import jakarta.validation.Valid;

/**
 * Staff event endpoints. All need sign-in (SecurityConfig); create and edit need the
 * Organizer role, so door staff can only read.
 */
@RestController
public class StaffEventController {

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final EventAdminService admin;
    private final Clock clock;

    public StaffEventController(EventRepository events, RegistrationRepository registrations,
                                EventAdminService admin, Clock clock) {
        this.events = events;
        this.registrations = registrations;
        this.admin = admin;
        this.clock = clock;
    }

    /** Dashboard: every event with its counts. Upcoming first (soonest first), then ended ones. */
    @GetMapping("/api/staff/events")
    @Transactional(readOnly = true)
    public List<StaffEventView> list() {
        Instant now = clock.instant();
        Map<Long, StaffEventView.Counts> counts = countsByEvent();
        Comparator<Event> upcomingFirst = Comparator
                .comparing((Event event) -> event.hasEnded(now))
                .thenComparing((a, b) -> a.hasEnded(now)
                        ? b.getStartsAt().compareTo(a.getStartsAt())
                        : a.getStartsAt().compareTo(b.getStartsAt()));
        return events.findAll().stream()
                .sorted(upcomingFirst)
                .map(event -> StaffEventView.of(event,
                        counts.getOrDefault(event.getId(), StaffEventView.Counts.NONE), now))
                .toList();
    }

    @GetMapping("/api/staff/events/{id}")
    @Transactional(readOnly = true)
    public StaffEventView get(@PathVariable Long id) {
        Event event = events.findById(id).orElseThrow(() -> new NotFoundException("Event not found."));
        return StaffEventView.of(event, countsByEvent().getOrDefault(id, StaffEventView.Counts.NONE),
                clock.instant());
    }

    @PostMapping("/api/staff/events")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffEventView create(@Valid @RequestBody EventForm form, @AuthenticationPrincipal StaffPrincipal staff) {
        Event event = admin.create(form, staff.id());
        return StaffEventView.of(event, StaffEventView.Counts.NONE, clock.instant());
    }

    @PutMapping("/api/staff/events/{id}")
    public StaffEventView update(@PathVariable Long id, @Valid @RequestBody EventForm form,
                                 @AuthenticationPrincipal StaffPrincipal staff) {
        admin.update(id, form, staff.id());
        return get(id);
    }

    private Map<Long, StaffEventView.Counts> countsByEvent() {
        Map<Long, Map<RegistrationStatus, Long>> raw = new HashMap<>();
        for (RegistrationRepository.EventStatusCount c : registrations.countAllByEventAndStatus()) {
            raw.computeIfAbsent(c.getEventId(), id -> new EnumMap<>(RegistrationStatus.class))
                    .put(c.getStatus(), c.getTotal());
        }
        Map<Long, StaffEventView.Counts> counts = new HashMap<>();
        raw.forEach((eventId, byStatus) -> counts.put(eventId, new StaffEventView.Counts(
                byStatus.getOrDefault(RegistrationStatus.CONFIRMED, 0L),
                byStatus.getOrDefault(RegistrationStatus.CHECKED_IN, 0L),
                byStatus.getOrDefault(RegistrationStatus.WAITLISTED, 0L),
                byStatus.getOrDefault(RegistrationStatus.CANCELLED, 0L))));
        return counts;
    }
}
