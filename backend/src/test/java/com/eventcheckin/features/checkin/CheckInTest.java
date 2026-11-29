package com.eventcheckin.features.checkin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.eventcheckin.IntegrationTest;
import com.eventcheckin.TestEvents;
import com.eventcheckin.features.auth.StaffPrincipal;
import com.eventcheckin.features.auth.StaffUser;
import com.eventcheckin.features.auth.StaffUserRepository;
import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventStatus;
import com.eventcheckin.features.registration.RegisterRequest;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationService;
import com.eventcheckin.features.registration.RegistrationStatus;

class CheckInTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired TestEvents testEvents;
    @Autowired RegistrationService registrationService;
    @Autowired RegistrationRepository registrations;
    @Autowired StaffUserRepository staffUsers;
    @Autowired CheckInService checkInService;

    private StaffPrincipal door;
    private Event event;

    @BeforeEach
    void setUp() {
        StaffUser doorUser = staffUsers.findByUsername("door").orElseThrow();
        door = new StaffPrincipal(doorUser.getId(), doorUser.getName(), doorUser.getUsername(),
                doorUser.getPasswordHash(), doorUser.getRole());
        event = testEvents.open(10);
    }

    @Test
    void validTicketIsCheckedInWithNameAndTimeIsSaved() throws Exception {
        String code = register(event, "Liza Soberano");

        checkIn(event, code)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("CHECKED_IN"))
                .andExpect(jsonPath("$.attendeeName").value("Liza Soberano"))
                .andExpect(jsonPath("$.checkedInCount").value(1))
                .andExpect(jsonPath("$.registeredCount").value(1));

        var saved = registrations.findByTicketCode(code).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(RegistrationStatus.CHECKED_IN);
        assertThat(saved.getCheckedInAt()).isNotNull();
        assertThat(saved.getCheckedInBy()).isEqualTo(door.id());
    }

    @Test
    void secondScanSaysAlreadyCheckedInWithTheFirstTime() throws Exception {
        String code = register(event, "Paolo Reyes");
        checkIn(event, code).andExpect(jsonPath("$.outcome").value("CHECKED_IN"));
        Instant firstCheckIn = registrations.findByTicketCode(code).orElseThrow().getCheckedInAt();

        checkIn(event, code)
                .andExpect(jsonPath("$.outcome").value("ALREADY_CHECKED_IN"))
                .andExpect(jsonPath("$.checkedInAt").isNotEmpty())
                .andExpect(jsonPath("$.checkedInCount").value(1));
        assertThat(registrations.findByTicketCode(code).orElseThrow().getCheckedInAt())
                .as("the first check-in time is kept").isEqualTo(firstCheckIn);
    }

    @Test
    void codesAreMatchedRegardlessOfCaseAndSpaces() throws Exception {
        String code = register(event, "Ana Cruz");
        checkIn(event, "  " + code.toLowerCase() + "  ").andExpect(jsonPath("$.outcome").value("CHECKED_IN"));
    }

    @Test
    void madeUpCodeIsInvalid() throws Exception {
        checkIn(event, "CDM-000001")
                .andExpect(jsonPath("$.outcome").value("INVALID"))
                .andExpect(jsonPath("$.attendeeName").doesNotExist());
    }

    @Test
    void realCodeFromAnotherEventIsInvalidAndRevealsNoName() throws Exception {
        Event other = testEvents.open(10);
        String otherCode = register(other, "Someone Else");

        checkIn(event, otherCode)
                .andExpect(jsonPath("$.outcome").value("INVALID"))
                .andExpect(jsonPath("$.attendeeName").doesNotExist());
        assertThat(registrations.findByTicketCode(otherCode).orElseThrow().getStatus())
                .isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void checkInOnlyWorksOnTheEventDay() throws Exception {
        Event tomorrow = testEvents.create(10, EventStatus.PUBLISHED, Instant.now().plus(Duration.ofDays(2)));
        String code = register(tomorrow, "Early Bird");

        checkIn(tomorrow, code).andExpect(jsonPath("$.outcome").value("NOT_EVENT_DAY"));
        assertThat(registrations.findByTicketCode(code).orElseThrow().getStatus())
                .isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void checkInNeedsSignIn() throws Exception {
        mvc.perform(post("/api/staff/events/{id}/checkins", event.getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ticketCode\":\"X\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void twoPhonesScanningTheSameTicketAtOnceOnlyOneChecksIn() throws Exception {
        String code = register(event, "Double Scan");
        int phones = 6;
        CountDownLatch together = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(phones);
        List<Future<CheckInOutcome>> results = new ArrayList<>();
        for (int i = 0; i < phones; i++) {
            results.add(pool.submit(() -> {
                together.await();
                return checkInService.checkIn(event.getId(), code, door.id()).outcome();
            }));
        }
        together.countDown();
        List<CheckInOutcome> outcomes = new ArrayList<>();
        for (Future<CheckInOutcome> result : results) {
            outcomes.add(result.get());
        }
        pool.shutdown();

        assertThat(outcomes).filteredOn(o -> o == CheckInOutcome.CHECKED_IN).hasSize(1);
        assertThat(outcomes).filteredOn(o -> o == CheckInOutcome.ALREADY_CHECKED_IN).hasSize(phones - 1);
    }

    private String register(Event target, String name) {
        return registrationService.register(target.getId(),
                new RegisterRequest(name, TestEvents.uniqueEmail(), "09171234567")).ticketCode();
    }

    private ResultActions checkIn(Event target, String code) throws Exception {
        return mvc.perform(post("/api/staff/events/{id}/checkins", target.getId())
                .with(user(door)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"ticketCode\":\"" + code + "\"}"));
    }
}
