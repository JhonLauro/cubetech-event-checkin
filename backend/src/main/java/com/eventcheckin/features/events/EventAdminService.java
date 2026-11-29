package com.eventcheckin.features.events;

import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventcheckin.features.audit.AuditService;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.shared.config.TimeConfig;
import com.eventcheckin.shared.error.FieldValidationException;
import com.eventcheckin.shared.error.NotFoundException;

/** Organizers create, edit, publish and close events. All rules are checked here on the server. */
@Service
public class EventAdminService {

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final AuditService audit;

    public EventAdminService(EventRepository events, RegistrationRepository registrations, AuditService audit) {
        this.events = events;
        this.registrations = registrations;
        this.audit = audit;
    }

    @Transactional
    public Event create(EventForm form, Long staffUserId) {
        Times times = validTimes(form);
        Event event = events.save(new Event(codePrefix(form.title()), form.title().trim(), description(form),
                form.venue().trim(), times.start(), times.end(), form.capacity(), form.status()));
        audit.record(staffUserId, event.getId(), AuditService.EVENT_CREATED, "EVENT", event.getId(),
                "Created \"" + event.getTitle() + "\" (" + event.getStatus() + ", capacity " + event.getCapacity() + ")");
        return event;
    }

    @Transactional
    public Event update(Long eventId, EventForm form, Long staffUserId) {
        // Lock the event so a registration cannot slip in while capacity is being lowered.
        Event event = events.findByIdForUpdate(eventId).orElseThrow(() -> new NotFoundException("Event not found."));
        Times times = validTimes(form);
        long taken = registrations.countByEventIdAndStatusIn(eventId, RegistrationStatus.COUNTS_TOWARD_CAPACITY);
        if (form.capacity() < taken) {
            throw new FieldValidationException("capacity", taken + " people are already registered, so capacity "
                    + "cannot be lower than " + taken + ".");
        }
        String before = event.getStatus() + ", capacity " + event.getCapacity();
        event.update(form.title().trim(), description(form), form.venue().trim(), times.start(), times.end(),
                form.capacity(), form.status());
        audit.record(staffUserId, eventId, AuditService.EVENT_UPDATED, "EVENT", eventId,
                "Edited \"" + event.getTitle() + "\" (was " + before + "; now " + event.getStatus()
                        + ", capacity " + event.getCapacity() + ")");
        return event;
    }

    private static Times validTimes(EventForm form) {
        if (!form.endTime().isAfter(form.startTime())) {
            throw new FieldValidationException("endTime", "End time must be after the start time.");
        }
        return new Times(form.date().atTime(form.startTime()).atZone(TimeConfig.CEBU).toInstant(),
                form.date().atTime(form.endTime()).atZone(TimeConfig.CEBU).toInstant());
    }

    private static String description(EventForm form) {
        return form.description() == null ? "" : form.description().trim();
    }

    /** Ticket code prefix from the title's initials, e.g. "Cebu Cloud Summit" becomes CCS. */
    static String codePrefix(String title) {
        String initials = Arrays.stream(title.trim().split("\\s+"))
                .map(word -> word.replaceAll("[^A-Za-z]", ""))
                .filter(word -> !word.isEmpty())
                .map(word -> word.substring(0, 1))
                .limit(4)
                .collect(Collectors.joining())
                .toUpperCase(Locale.ROOT);
        return initials.isEmpty() ? "EVT" : initials;
    }

    private record Times(Instant start, Instant end) {
    }
}
