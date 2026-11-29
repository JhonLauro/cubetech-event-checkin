package com.eventcheckin.features.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.eventcheckin.IntegrationTest;
import com.eventcheckin.TestEvents;
import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventStatus;

class RegistrationControllerTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired TestEvents testEvents;
    @Autowired RegistrationRepository registrations;

    @Test
    void registeringReturnsATicketWithAnUnguessableCode() throws Exception {
        Event event = testEvents.open(10);

        register(event.getId(), "Juan Dela Cruz", TestEvents.uniqueEmail(), "09171234567")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketCode").value(matchesPattern("TST-[2-9A-HJKMNP-TV-Z]{10}")))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.attendeeName").value("Juan Dela Cruz"))
                .andExpect(jsonPath("$.eventTitle").value(event.getTitle()));

        assertThat(registrations.countByEventIdAndStatusIn(event.getId(),
                RegistrationStatus.COUNTS_TOWARD_CAPACITY)).isEqualTo(1);
    }

    @Test
    void badEmailAndTenDigitMobileBothShowFieldErrors() throws Exception {
        Event event = testEvents.open(10);

        register(event.getId(), "", "not-an-email", "0917123456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").value("Enter a valid email, like name@example.com."))
                .andExpect(jsonPath("$.fieldErrors.mobile").exists());
    }

    @Test
    void mobileMustStartWith09() throws Exception {
        register(testEvents.open(10).getId(), "Ana Cruz", TestEvents.uniqueEmail(), "08171234567")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.mobile").exists());
    }

    @Test
    void sameEmailCannotRegisterTwiceEvenWithDifferentCase() throws Exception {
        Event event = testEvents.open(10);
        String email = TestEvents.uniqueEmail();

        register(event.getId(), "Ana Cruz", email, "09171234567").andExpect(status().isCreated());
        register(event.getId(), "Ana Cruz", email.toUpperCase(), "09171234567")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));
    }

    @Test
    void serverRejectsRegistrationWhenEventIsFull() throws Exception {
        Event event = testEvents.open(1);
        register(event.getId(), "First Person", TestEvents.uniqueEmail(), "09171234567")
                .andExpect(status().isCreated());

        register(event.getId(), "Second Person", TestEvents.uniqueEmail(), "09171234568")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EVENT_FULL"));
    }

    @Test
    void endedAndClosedEventsRejectRegistration() throws Exception {
        Event ended = testEvents.create(10, EventStatus.PUBLISHED, Instant.now().minus(Duration.ofDays(2)));
        Event closed = testEvents.create(10, EventStatus.CLOSED, Instant.now().plus(Duration.ofDays(2)));

        register(ended.getId(), "Ana Cruz", TestEvents.uniqueEmail(), "09171234567")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REGISTRATION_CLOSED"));
        register(closed.getId(), "Ana Cruz", TestEvents.uniqueEmail(), "09171234567")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REGISTRATION_CLOSED"));
    }

    @Test
    void draftEventsCannotBeRegisteredFor() throws Exception {
        Event draft = testEvents.create(10, EventStatus.DRAFT, Instant.now().plus(Duration.ofDays(2)));

        register(draft.getId(), "Ana Cruz", TestEvents.uniqueEmail(), "09171234567")
                .andExpect(status().isNotFound());
    }

    private ResultActions register(Long eventId, String name, String email, String mobile) throws Exception {
        String body = """
                {"fullName": "%s", "email": "%s", "mobile": "%s"}
                """.formatted(name, email, mobile);
        return mvc.perform(post("/api/events/{id}/registrations", eventId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
