package com.eventcheckin.features.registration;

import java.time.Clock;
import java.time.Instant;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventRepository;
import com.eventcheckin.features.events.EventStatus;
import com.eventcheckin.features.tickets.TicketView;
import com.eventcheckin.shared.error.ConflictException;
import com.eventcheckin.shared.error.NotFoundException;

/**
 * Registers attendees. Every rule is checked here on the server, never only on the screen:
 * the event must be open, the email must not already be registered, and a spot must be free
 * (or the attendee asked to join the waitlist).
 */
@Service
public class RegistrationService {

    static final String DUPLICATE_EMAIL = "DUPLICATE_EMAIL";
    static final String EVENT_FULL = "EVENT_FULL";
    static final String REGISTRATION_CLOSED = "REGISTRATION_CLOSED";

    private static final String ONE_ACTIVE_EMAIL_INDEX = "registrations_one_active_email_per_event";

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final TicketCodeGenerator ticketCodes;
    private final Clock clock;

    public RegistrationService(EventRepository events, RegistrationRepository registrations,
                               TicketCodeGenerator ticketCodes, Clock clock) {
        this.events = events;
        this.registrations = registrations;
        this.ticketCodes = ticketCodes;
        this.clock = clock;
    }

    @Transactional
    public TicketView register(Long eventId, RegisterRequest form) {
        RegisterRequest request = form.normalized();
        Instant now = clock.instant();

        // Lock the event row first: registrations for the same event now run one at a time,
        // so two people cannot both take the last spot.
        Event event = events.findByIdForUpdate(eventId)
                .filter(found -> found.getStatus() != EventStatus.DRAFT)
                .orElseThrow(() -> new NotFoundException("Event not found."));

        if (event.getStatus() == EventStatus.CLOSED || event.hasEnded(now)) {
            throw new ConflictException(REGISTRATION_CLOSED, "Registration for this event is closed.");
        }
        if (registrations.existsActiveByEventIdAndEmail(eventId, request.email())) {
            throw duplicateEmail();
        }
        long taken = registrations.countByEventIdAndStatusIn(eventId, RegistrationStatus.COUNTS_TOWARD_CAPACITY);
        boolean full = taken >= event.getCapacity();
        if (full && !request.joinWaitlist()) {
            throw new ConflictException(EVENT_FULL, "Sorry, this event is full. You can join the waitlist instead.");
        }
        RegistrationStatus status = full ? RegistrationStatus.WAITLISTED : RegistrationStatus.CONFIRMED;

        Registration registration = new Registration(eventId, request.fullName(), request.email(),
                request.mobile(), uniqueTicketCode(event), status, now);
        try {
            registrations.saveAndFlush(registration);
        } catch (DataIntegrityViolationException ex) {
            // Safety net: the database's unique index also blocks a duplicate active email.
            if (String.valueOf(ex.getMostSpecificCause().getMessage()).contains(ONE_ACTIVE_EMAIL_INDEX)) {
                throw duplicateEmail();
            }
            throw ex;
        }
        return TicketView.of(registration, event, waitlistPosition(registration));
    }

    /** 1-based waitlist position, or null when the registration is not waitlisted. */
    @Transactional(readOnly = true)
    public Integer waitlistPosition(Registration registration) {
        if (registration.getStatus() != RegistrationStatus.WAITLISTED) {
            return null;
        }
        return (int) registrations.countWaitlistedAhead(registration.getEventId(),
                registration.getRegisteredAt(), registration.getId()) + 1;
    }

    private String uniqueTicketCode(Event event) {
        // A clash is practically impossible with ~49 random bits, but never trust "practically".
        String code;
        do {
            code = ticketCodes.newCode(event.getCodePrefix());
        } while (registrations.existsByTicketCode(code));
        return code;
    }

    private static ConflictException duplicateEmail() {
        return new ConflictException(DUPLICATE_EMAIL,
                "This email is already registered for this event. Use Find my ticket to see your ticket.");
    }
}
