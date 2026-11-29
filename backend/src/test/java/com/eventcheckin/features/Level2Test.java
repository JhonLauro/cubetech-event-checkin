package com.eventcheckin.features;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.eventcheckin.IntegrationTest;
import com.eventcheckin.TestEvents;
import com.eventcheckin.features.audit.AuditLogRepository;
import com.eventcheckin.features.auth.StaffPrincipal;
import com.eventcheckin.features.auth.StaffUser;
import com.eventcheckin.features.auth.StaffUserRepository;
import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.registration.RegisterRequest;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationService;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.shared.config.TimeConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** The Level 2 acceptance checks, run against the real app and an embedded PostgreSQL. */
class Level2Test extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired TestEvents testEvents;
    @Autowired RegistrationService registrationService;
    @Autowired RegistrationRepository registrations;
    @Autowired StaffUserRepository staffUsers;
    @Autowired AuditLogRepository auditLogs;

    private StaffPrincipal organizer;
    private StaffPrincipal door;

    @BeforeEach
    void staff() {
        organizer = principal("organizer");
        door = principal("door");
    }

    // ---- 07 Event management ----

    @Test
    void draftIsHiddenUntilPublished() throws Exception {
        long id = createEvent("Level Two Draft Night", "DRAFT", 10);
        mvc.perform(get("/api/events")).andExpect(jsonPath("$[*].title").value(not(hasItem("Level Two Draft Night"))));

        saveEvent(id, "Level Two Draft Night", "PUBLISHED", 10, "18:00", "21:00").andExpect(status().isOk());
        mvc.perform(get("/api/events")).andExpect(jsonPath("$[*].title").value(hasItem("Level Two Draft Night")));
    }

    @Test
    void endTimeBeforeStartTimeIsBlocked() throws Exception {
        mvc.perform(post("/api/staff/events").with(user(organizer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("Bad Times", "PUBLISHED", 10, "18:00", "17:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.endTime").value("End time must be after the start time."));
    }

    @Test
    void capacityCannotGoBelowRegistered() throws Exception {
        long id = createEvent("Capacity Check", "PUBLISHED", 5);
        register(id, "One");
        register(id, "Two");
        saveEvent(id, "Capacity Check", "PUBLISHED", 1, "18:00", "21:00")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.capacity").value(
                        "2 people are already registered, so capacity cannot be lower than 2."));
    }

    @Test
    void doorStaffCannotCreateOrEditEvents() throws Exception {
        mvc.perform(post("/api/staff/events").with(user(door)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("Nope", "DRAFT", 10, "18:00", "21:00")))
                .andExpect(status().isForbidden());
    }

    // ---- 08 Waitlist, 09 Cancel ----

    @Test
    void fullEventWaitlistCancelAndPromoteFlow() throws Exception {
        Event event = testEvents.open(1);
        String confirmed = register(event.getId(), "First");
        mvc.perform(registration(event.getId(), "Second", false)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EVENT_FULL"));

        // Join the waitlist and see the position.
        String waitlisted = json.readTree(mvc.perform(registration(event.getId(), "Second", true))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.status").value("WAITLISTED"))
                        .andExpect(jsonPath("$.waitlistPosition").value(1))
                        .andReturn().getResponse().getContentAsString())
                .get("ticketCode").asText();

        // A waitlisted ticket does not check in.
        checkIn(event.getId(), waitlisted).andExpect(jsonPath("$.outcome").value("WAITLISTED"));

        // Promote with no free spot: refused.
        promote(event.getId()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NO_SPOT_AVAILABLE"));

        // Cancel the confirmed one: spots left goes up by 1, and scanning it says Cancelled.
        mvc.perform(get("/api/events/{id}", event.getId())).andExpect(jsonPath("$.spotsLeft").value(0));
        Long confirmedId = registrations.findByTicketCode(confirmed).orElseThrow().getId();
        mvc.perform(post("/api/staff/registrations/{id}/cancel", confirmedId).with(user(organizer)).with(csrf()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/events/{id}", event.getId())).andExpect(jsonPath("$.spotsLeft").value(1));
        checkIn(event.getId(), confirmed).andExpect(jsonPath("$.outcome").value("CANCELLED"));

        // Promote the first waitlisted person: they now check in successfully.
        promote(event.getId()).andExpect(status().isOk());
        checkIn(event.getId(), waitlisted).andExpect(jsonPath("$.outcome").value("CHECKED_IN"));
    }

    @Test
    void attendeeCanCancelOwnRegistrationButNotAfterCheckIn() throws Exception {
        Event event = testEvents.open(5);
        String email = TestEvents.uniqueEmail();
        String code = registrationService.register(event.getId(),
                new RegisterRequest("Self Cancel", email, "09171234567")).ticketCode();
        String other = register(event.getId(), "Checked Person");

        mvc.perform(post("/api/tickets/cancel").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ticketCode\":\"" + code + "\",\"contact\":\"" + email + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));

        // A cancelled registration does not block registering again with the same email.
        registrationService.register(event.getId(), new RegisterRequest("Self Cancel", email, "09171234567"));

        checkIn(event.getId(), other).andExpect(jsonPath("$.outcome").value("CHECKED_IN"));
        Long otherId = registrations.findByTicketCode(other).orElseThrow().getId();
        mvc.perform(post("/api/staff/registrations/{id}/cancel", otherId).with(user(organizer)).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANNOT_CANCEL_CHECKED_IN"));
    }

    // ---- 11 Undo check-in ----

    @Test
    void undoCheckInAllowsCheckingInAgainAndIsRecorded() throws Exception {
        Event event = testEvents.open(5);
        String code = register(event.getId(), "Undo Me");
        checkIn(event.getId(), code).andExpect(jsonPath("$.outcome").value("CHECKED_IN"));
        Long id = registrations.findByTicketCode(code).orElseThrow().getId();

        mvc.perform(post("/api/staff/registrations/{id}/undo-checkin", id).with(user(door)).with(csrf()))
                .andExpect(status().isOk());
        assertThat(registrations.findById(id).orElseThrow().getStatus()).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(auditLogs.findByTargetTypeAndTargetIdOrderByCreatedAtAsc("REGISTRATION", id))
                .anySatisfy(log -> {
                    assertThat(log.getAction()).isEqualTo("CHECK_IN_UNDONE");
                    assertThat(log.getStaffUserId()).isEqualTo(door.id());
                    assertThat(log.getCreatedAt()).isNotNull();
                });

        checkIn(event.getId(), code).andExpect(jsonPath("$.outcome").value("CHECKED_IN"));
    }

    // ---- 10 Dashboard and CSV ----

    @Test
    void dashboardCountsMatchAndCsvExports() throws Exception {
        Event event = testEvents.open(2);
        String a = register(event.getId(), "Dash One");
        register(event.getId(), "Dash Two, \"Quoted\"");
        mvc.perform(registration(event.getId(), "Dash Wait", true)).andExpect(status().isCreated());
        checkIn(event.getId(), a);

        JsonNode dashboard = json.readTree(mvc.perform(get("/api/staff/events/{id}", event.getId()).with(user(organizer)))
                .andReturn().getResponse().getContentAsString());
        assertThat(dashboard.get("registered").asInt()).isEqualTo(2);
        assertThat(dashboard.get("checkedIn").asInt()).isEqualTo(1);
        assertThat(dashboard.get("waitlisted").asInt()).isEqualTo(1);
        assertThat(dashboard.get("noShows").asInt()).isEqualTo(1); // started today, one confirmed not checked in

        mvc.perform(get("/api/staff/events/{id}/attendees", event.getId()).with(user(organizer)))
                .andExpect(jsonPath("$.registered").value(2))
                .andExpect(jsonPath("$.checkedIn").value(1));

        String csv = mvc.perform(get("/api/staff/events/{id}/attendees.csv", event.getId()).with(user(door)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿Name,Email,Mobile,Ticket code,Status,Registered at,Checked in at");
        assertThat(csv).contains("\"Dash Two, \"\"Quoted\"\"\"");
        assertThat(csv.lines().count()).isEqualTo(4);
    }

    // ---- helpers ----

    private long createEvent(String title, String status, int capacity) throws Exception {
        String body = mvc.perform(post("/api/staff/events").with(user(organizer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson(title, status, capacity, "18:00", "21:00")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private ResultActions saveEvent(long id, String title, String status, int capacity, String start, String end)
            throws Exception {
        return mvc.perform(put("/api/staff/events/{id}", id).with(user(organizer)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(eventJson(title, status, capacity, start, end)));
    }

    private static String eventJson(String title, String status, int capacity, String start, String end) {
        String date = LocalDate.now(TimeConfig.CEBU).plusDays(7).toString();
        return """
                {"title":"%s","description":"Test","venue":"Test venue","date":"%s",
                 "startTime":"%s","endTime":"%s","capacity":%d,"status":"%s"}
                """.formatted(title, date, start, end, capacity, status);
    }

    private String register(Long eventId, String name) {
        return registrationService.register(eventId,
                new RegisterRequest(name, TestEvents.uniqueEmail(), "09171234567")).ticketCode();
    }

    private org.springframework.test.web.servlet.RequestBuilder registration(Long eventId, String name, boolean waitlist) {
        return post("/api/events/{id}/registrations", eventId).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"" + name + "\",\"email\":\"" + TestEvents.uniqueEmail()
                        + "\",\"mobile\":\"09171234567\",\"waitlist\":" + waitlist + "}");
    }

    private ResultActions checkIn(Long eventId, String code) throws Exception {
        return mvc.perform(post("/api/staff/events/{id}/checkins", eventId).with(user(door)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"ticketCode\":\"" + code + "\"}"));
    }

    private ResultActions promote(Long eventId) throws Exception {
        return mvc.perform(post("/api/staff/events/{id}/waitlist/promote", eventId).with(user(organizer)).with(csrf()));
    }

    private StaffPrincipal principal(String username) {
        StaffUser u = staffUsers.findByUsername(username).orElseThrow();
        return new StaffPrincipal(u.getId(), u.getName(), u.getUsername(), u.getPasswordHash(), u.getRole());
    }
}
