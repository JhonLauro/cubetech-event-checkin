package com.eventcheckin.features.tickets;

import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventRepository;
import com.eventcheckin.features.registration.Registration;
import com.eventcheckin.features.registration.RegistrationActions;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationService;
import com.eventcheckin.shared.error.NotFoundException;

/**
 * Finds a ticket again, and lets the attendee cancel it. Both need the ticket code and the
 * matching email (or mobile). Any wrong combination gives the same "Ticket not found" answer,
 * so nothing is revealed about whether the code exists or who it belongs to.
 */
@Service
public class TicketLookupService {

    static final String NOT_FOUND_MESSAGE = "Ticket not found. Check your ticket code and email or mobile number.";

    private final RegistrationRepository registrations;
    private final EventRepository events;
    private final RegistrationService registrationService;
    private final RegistrationActions actions;

    public TicketLookupService(RegistrationRepository registrations, EventRepository events,
                               RegistrationService registrationService, RegistrationActions actions) {
        this.registrations = registrations;
        this.events = events;
        this.registrationService = registrationService;
        this.actions = actions;
    }

    @Transactional(readOnly = true)
    public TicketView lookup(TicketLookupRequest request) {
        return view(find(request));
    }

    /**
     * The attendee cancels their own registration (Confirmed or Waitlisted only).
     * Not one big transaction on purpose: the cancel runs in its own transaction with a fresh read.
     */
    public TicketView cancel(TicketLookupRequest request) {
        Registration registration = find(request);
        return view(actions.cancel(registration.getId(), null));
    }

    private Registration find(TicketLookupRequest request) {
        String code = request.ticketCode().trim().toUpperCase(Locale.ROOT);
        String contact = request.contact().trim();
        return registrations.findByTicketCode(code)
                .filter(found -> matchesContact(found, contact))
                .orElseThrow(() -> new NotFoundException(NOT_FOUND_MESSAGE));
    }

    private TicketView view(Registration registration) {
        Event event = events.findById(registration.getEventId())
                .orElseThrow(() -> new NotFoundException(NOT_FOUND_MESSAGE));
        return TicketView.of(registration, event, registrationService.waitlistPosition(registration));
    }

    private static boolean matchesContact(Registration registration, String contact) {
        return registration.getEmail().equalsIgnoreCase(contact)
                || registration.getMobile().equals(contact);
    }
}
