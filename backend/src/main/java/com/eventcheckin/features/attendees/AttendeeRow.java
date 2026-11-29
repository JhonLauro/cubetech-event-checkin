package com.eventcheckin.features.attendees;

import com.eventcheckin.features.registration.Registration;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.shared.time.CebuTime;

/** One row of the staff attendee table. Times are Cebu time labels. */
public record AttendeeRow(
        Long id,
        String fullName,
        String email,
        String mobile,
        String ticketCode,
        RegistrationStatus status,
        String registeredAt,
        String checkedInAt) {

    static AttendeeRow of(Registration registration) {
        return new AttendeeRow(
                registration.getId(),
                registration.getFullName(),
                registration.getEmail(),
                registration.getMobile(),
                registration.getTicketCode(),
                registration.getStatus(),
                CebuTime.dateTimeLabel(registration.getRegisteredAt()),
                registration.getCheckedInAt() == null ? null : CebuTime.dateTimeLabel(registration.getCheckedInAt()));
    }
}
