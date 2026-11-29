package com.eventcheckin.features.registration;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventcheckin.features.audit.AuditService;
import com.eventcheckin.features.auth.StaffUserRepository;
import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventRepository;
import com.eventcheckin.shared.error.ConflictException;
import com.eventcheckin.shared.error.NotFoundException;
import com.eventcheckin.shared.time.CebuTime;

/**
 * Changes to an existing registration: cancel, promote from the waitlist, undo a check-in.
 * Actions that change the number of free spots lock the event row first, like registering does.
 */
@Service
public class RegistrationActions {

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final StaffUserRepository staffUsers;
    private final AuditService audit;
    private final Clock clock;

    public RegistrationActions(EventRepository events, RegistrationRepository registrations,
                               StaffUserRepository staffUsers, AuditService audit, Clock clock) {
        this.events = events;
        this.registrations = registrations;
        this.staffUsers = staffUsers;
        this.audit = audit;
        this.clock = clock;
    }

    /**
     * Cancels a Confirmed or Waitlisted registration and frees its spot.
     *
     * @param staffUserId the staff member cancelling, or null when the attendee cancels their own
     */
    @Transactional
    public Registration cancel(Long registrationId, Long staffUserId) {
        lockEventOf(registrationId);
        if (registrations.cancelIfActive(registrationId, clock.instant()) == 0) {
            Registration current = registrations.findById(registrationId).orElseThrow();
            throw current.getStatus() == RegistrationStatus.CHECKED_IN
                    ? new ConflictException("CANNOT_CANCEL_CHECKED_IN",
                            "This person is already checked in, so the registration cannot be cancelled.")
                    : new ConflictException("ALREADY_CANCELLED", "This registration is already cancelled.");
        }
        Registration registration = registrations.findById(registrationId).orElseThrow();
        audit.record(staffUserId, registration.getEventId(), AuditService.REGISTRATION_CANCELLED, "REGISTRATION",
                registration.getId(), (staffUserId == null ? "Attendee cancelled " : "Cancelled ")
                        + registration.getFullName() + " (" + registration.getTicketCode() + ")");
        return registration;
    }

    /** Gives the first person on the waitlist a confirmed ticket, if a spot is free. */
    @Transactional
    public Registration promoteFirst(Long eventId, Long staffUserId) {
        Event event = events.findByIdForUpdate(eventId).orElseThrow(() -> new NotFoundException("Event not found."));
        long taken = registrations.countByEventIdAndStatusIn(eventId, RegistrationStatus.COUNTS_TOWARD_CAPACITY);
        if (taken >= event.getCapacity()) {
            throw new ConflictException("NO_SPOT_AVAILABLE",
                    "No spot is free yet. Cancel a registration or raise the capacity first.");
        }
        Registration first = registrations
                .findFirstByEventIdAndStatusOrderByRegisteredAtAscIdAsc(eventId, RegistrationStatus.WAITLISTED)
                .orElseThrow(() -> new ConflictException("WAITLIST_EMPTY", "No one is on the waitlist."));
        first.promote(clock.instant());
        audit.record(staffUserId, eventId, AuditService.WAITLIST_PROMOTED, "REGISTRATION", first.getId(),
                "Promoted " + first.getFullName() + " (" + first.getTicketCode() + ") from the waitlist");
        return first;
    }

    /** Reverses a mistaken check-in and records who undid it and when. */
    @Transactional
    public Registration undoCheckIn(Long registrationId, Long staffUserId) {
        Registration registration = registrations.findById(registrationId)
                .orElseThrow(() -> new NotFoundException("Registration not found."));
        if (registration.getStatus() != RegistrationStatus.CHECKED_IN) {
            throw new ConflictException("NOT_CHECKED_IN", "This ticket is not checked in.");
        }
        Instant firstCheckIn = registration.getCheckedInAt();
        String firstBy = registration.getCheckedInBy() == null ? "staff" : staffUsers
                .findById(registration.getCheckedInBy()).map(u -> u.getName()).orElse("staff");
        registration.undoCheckIn();
        audit.record(staffUserId, registration.getEventId(), AuditService.CHECK_IN_UNDONE, "REGISTRATION",
                registration.getId(), "Undid check-in of " + registration.getFullName() + " (checked in at "
                        + CebuTime.timeLabel(firstCheckIn) + " by " + firstBy + ")");
        return registration;
    }

    /** Locks the registration's event row, so spot counts for that event change one request at a time. */
    private void lockEventOf(Long registrationId) {
        Long eventId = registrations.findEventIdById(registrationId)
                .orElseThrow(() -> new NotFoundException("Registration not found."));
        events.findByIdForUpdate(eventId);
    }
}
