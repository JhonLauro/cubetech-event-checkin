package com.eventcheckin.features.attendees;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import com.eventcheckin.IntegrationTest;
import com.eventcheckin.TestEvents;
import com.eventcheckin.features.auth.StaffPrincipal;
import com.eventcheckin.features.auth.StaffUser;
import com.eventcheckin.features.auth.StaffUserRepository;
import com.eventcheckin.features.checkin.CheckInService;
import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.registration.RegisterRequest;
import com.eventcheckin.features.registration.RegistrationService;

class AttendeeListTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired TestEvents testEvents;
    @Autowired RegistrationService registrationService;
    @Autowired CheckInService checkInService;
    @Autowired StaffUserRepository staffUsers;

    @Test
    void showsEveryRegistrationWithCorrectTotals() throws Exception {
        StaffUser organizer = staffUsers.findByUsername("organizer").orElseThrow();
        Event event = testEvents.open(30);
        Event otherEvent = testEvents.open(30);

        String first = register(event, "Maria Santos", "maria.list@example.com");
        register(event, "Paolo Reyes", "paolo.list@example.com");
        register(event, "Andrea Lim", "andrea.list@example.com");
        register(otherEvent, "Not In This Event", "other.list@example.com");
        checkInService.checkIn(event.getId(), first, organizer.getId());

        mvc.perform(get("/api/staff/events/{id}/attendees", event.getId()).with(user(principal(organizer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(30))
                .andExpect(jsonPath("$.registered").value(3))
                .andExpect(jsonPath("$.checkedIn").value(1))
                .andExpect(jsonPath("$.attendees", hasSize(3)))
                .andExpect(jsonPath("$.attendees[0].fullName").value("Maria Santos"))
                .andExpect(jsonPath("$.attendees[0].email").value("maria.list@example.com"))
                .andExpect(jsonPath("$.attendees[0].mobile").value("09171234567"))
                .andExpect(jsonPath("$.attendees[0].ticketCode").value(first))
                .andExpect(jsonPath("$.attendees[0].status").value("CHECKED_IN"))
                .andExpect(jsonPath("$.attendees[0].registeredAt").isNotEmpty())
                .andExpect(jsonPath("$.attendees[0].checkedInAt").isNotEmpty())
                .andExpect(jsonPath("$.attendees[1].status").value("CONFIRMED"))
                .andExpect(jsonPath("$.attendees[1].checkedInAt").doesNotExist());
    }

    @Test
    void attendeeListNeedsSignIn() throws Exception {
        Event event = testEvents.open(30);
        mvc.perform(get("/api/staff/events/{id}/attendees", event.getId()))
                .andExpect(status().isUnauthorized());
    }

    private String register(Event event, String name, String email) {
        // Each test uses a fresh event, so these fixed emails never clash.
        return registrationService.register(event.getId(),
                new RegisterRequest(name, email, "09171234567")).ticketCode();
    }

    private static StaffPrincipal principal(StaffUser user) {
        return new StaffPrincipal(user.getId(), user.getName(), user.getUsername(), user.getPasswordHash(),
                user.getRole());
    }
}
