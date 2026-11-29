package com.eventcheckin.features.attendees;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eventcheckin.features.audit.AuditService;
import com.eventcheckin.features.auth.StaffPrincipal;
import com.eventcheckin.features.registration.Registration;
import com.eventcheckin.features.registration.RegistrationActions;

/**
 * Staff actions on the attendee list. Cancel and promote need the Organizer role
 * (SecurityConfig); undo check-in, CSV export and the activity list are open to all staff.
 */
@RestController
public class AttendeeActionsController {

    private final RegistrationActions actions;
    private final AttendeeController attendees;
    private final AuditService audit;

    public AttendeeActionsController(RegistrationActions actions, AttendeeController attendees, AuditService audit) {
        this.actions = actions;
        this.attendees = attendees;
        this.audit = audit;
    }

    @PostMapping("/api/staff/registrations/{id}/cancel")
    public Map<String, String> cancel(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        Registration cancelled = actions.cancel(id, staff.id());
        return Map.of("message", "Cancelled " + cancelled.getFullName() + ". One spot is free again.");
    }

    @PostMapping("/api/staff/events/{eventId}/waitlist/promote")
    public Map<String, String> promote(@PathVariable Long eventId, @AuthenticationPrincipal StaffPrincipal staff) {
        Registration promoted = actions.promoteFirst(eventId, staff.id());
        return Map.of("message", promoted.getFullName() + " now has a confirmed ticket.");
    }

    @PostMapping("/api/staff/registrations/{id}/undo-checkin")
    public Map<String, String> undoCheckIn(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal staff) {
        Registration registration = actions.undoCheckIn(id, staff.id());
        return Map.of("message", "Check-in undone for " + registration.getFullName() + ". They can check in again.");
    }

    @GetMapping("/api/staff/events/{eventId}/activity")
    public List<AuditService.ActivityView> activity(@PathVariable Long eventId) {
        return audit.forEvent(eventId);
    }

    /** The attendee list as CSV. A UTF-8 byte-order mark makes Excel read names with ñ correctly. */
    @GetMapping("/api/staff/events/{eventId}/attendees.csv")
    public ResponseEntity<byte[]> exportCsv(@PathVariable Long eventId) {
        AttendeeList list = attendees.list(eventId);
        StringBuilder csv = new StringBuilder("﻿");
        csv.append("Name,Email,Mobile,Ticket code,Status,Registered at,Checked in at\r\n");
        for (AttendeeRow row : list.attendees()) {
            csv.append(String.join(",", cell(row.fullName()), cell(row.email()), cell(row.mobile()),
                    cell(row.ticketCode()), cell(row.status().name()), cell(row.registeredAt()),
                    cell(row.checkedInAt()))).append("\r\n");
        }
        String filename = "attendees-" + list.eventTitle().replaceAll("[^A-Za-z0-9]+", "-").toLowerCase() + ".csv";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Quotes a CSV cell. Values starting with = + - @ get a leading apostrophe so Excel
     * shows them as text instead of running them as formulas (CSV injection).
     */
    static String cell(String value) {
        if (value == null) {
            return "";
        }
        String safe = value.matches("^[=+\\-@\\t\\r].*") ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
