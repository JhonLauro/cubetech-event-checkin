package com.eventcheckin.features.checkin;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventcheckin.features.audit.AuditService;
import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventRepository;
import com.eventcheckin.features.registration.Registration;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.shared.config.TimeConfig;
import com.eventcheckin.shared.error.NotFoundException;
import com.eventcheckin.shared.time.CebuTime;

/**
 * Door check-in. Two checks, in order:
 * <ol>
 *   <li>Does the code belong to the event chosen on the screen? If not: Invalid ticket.</li>
 *   <li>What is its status? Only a Confirmed ticket is checked in.</li>
 * </ol>
 * Check-in only works on the event day (Cebu time).
 */
@Service
public class CheckInService {

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final AuditService audit;
    private final Clock clock;

    public CheckInService(EventRepository events, RegistrationRepository registrations, AuditService audit,
                          Clock clock) {
        this.events = events;
        this.registrations = registrations;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public CheckInResult checkIn(Long eventId, String rawCode, Long staffUserId) {
        Event event = events.findById(eventId).orElseThrow(() -> new NotFoundException("Event not found."));
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        Instant now = clock.instant();

        if (!isEventDay(event, now)) {
            return result(event, CheckInOutcome.NOT_EVENT_DAY,
                    "Check-in only works on the event day (" + CebuTime.dateLabel(event.getStartsAt()) + ").",
                    code, null, null);
        }

        // Check 1: the code must exist AND belong to this event.
        Optional<Registration> found = registrations.findByTicketCode(code)
                .filter(registration -> registration.getEventId().equals(eventId));
        if (found.isEmpty()) {
            return result(event, CheckInOutcome.INVALID, "This code does not exist or is not for this event.",
                    code, null, null);
        }
        Registration registration = found.get();

        // Check 2: its status. The UPDATE only succeeds if the ticket is still Confirmed,
        // so if two staff phones scan the same ticket at once, only one gets "Checked in".
        if (registration.getStatus() == RegistrationStatus.CONFIRMED
                && registrations.checkInIfConfirmed(registration.getId(), now, staffUserId) == 1) {
            audit.record(staffUserId, eventId, AuditService.CHECK_IN, "REGISTRATION", registration.getId(),
                    "Checked in " + registration.getFullName() + " (" + code + ")");
            return result(event, CheckInOutcome.CHECKED_IN, "Valid ticket. Welcome them in.",
                    code, registration.getFullName(), CebuTime.dateTimeLabel(now));
        }

        Registration current = registrations.findById(registration.getId()).orElseThrow();
        return switch (current.getStatus()) {
            case CHECKED_IN -> result(event, CheckInOutcome.ALREADY_CHECKED_IN,
                    "First checked in at " + CebuTime.dateTimeLabel(current.getCheckedInAt()) + ".",
                    code, current.getFullName(), CebuTime.dateTimeLabel(current.getCheckedInAt()));
            case WAITLISTED -> result(event, CheckInOutcome.WAITLISTED,
                    "This person has no confirmed spot yet. Do not let them in.",
                    code, current.getFullName(), null);
            case CANCELLED -> result(event, CheckInOutcome.CANCELLED,
                    "This registration was cancelled and the ticket is no longer valid.",
                    code, current.getFullName(), null);
            case CONFIRMED -> throw new IllegalStateException("Ticket still Confirmed after check-in attempt.");
        };
    }

    private boolean isEventDay(Event event, Instant now) {
        LocalDate today = now.atZone(TimeConfig.CEBU).toLocalDate();
        LocalDate eventDay = event.getStartsAt().atZone(TimeConfig.CEBU).toLocalDate();
        return today.equals(eventDay);
    }

    private CheckInResult result(Event event, CheckInOutcome outcome, String message, String code,
                                 String attendeeName, String checkedInAt) {
        long checkedIn = registrations.countByEventIdAndStatusIn(event.getId(),
                EnumSet.of(RegistrationStatus.CHECKED_IN));
        long registered = registrations.countByEventIdAndStatusIn(event.getId(),
                RegistrationStatus.COUNTS_TOWARD_CAPACITY);
        return new CheckInResult(outcome, message, code, attendeeName, checkedInAt, checkedIn, registered);
    }
}
