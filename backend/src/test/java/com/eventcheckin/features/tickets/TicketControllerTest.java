package com.eventcheckin.features.tickets;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.eventcheckin.IntegrationTest;
import com.eventcheckin.TestEvents;
import com.eventcheckin.features.registration.RegisterRequest;
import com.eventcheckin.features.registration.RegistrationService;

class TicketControllerTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired TestEvents testEvents;
    @Autowired RegistrationService registrationService;

    private String code;
    private String email;

    @BeforeEach
    void registerSomeone() {
        email = TestEvents.uniqueEmail();
        TicketView ticket = registrationService.register(testEvents.open(10).getId(),
                new RegisterRequest("Rosa Bautista", email, "09281234567"));
        code = ticket.ticketCode();
    }

    @Test
    void findsTicketWithCodeAndEmail() throws Exception {
        lookup(code, email)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketCode").value(code))
                .andExpect(jsonPath("$.attendeeName").value("Rosa Bautista"));
    }

    @Test
    void findsTicketWithCodeAndMobile() throws Exception {
        lookup(code, "09281234567").andExpect(status().isOk());
    }

    @Test
    void ignoresCaseAndSpacesInCodeAndEmail() throws Exception {
        lookup("  " + code.toLowerCase() + " ", email.toUpperCase()).andExpect(status().isOk());
    }

    @Test
    void wrongEmailShowsTicketNotFoundAndNoDetails() throws Exception {
        lookup(code, "someone.else@example.com")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString("Ticket not found")))
                .andExpect(content().string(not(containsString("Rosa"))))
                .andExpect(content().string(not(containsString(code))));
    }

    @Test
    void unknownCodeGivesTheSameAnswerAsWrongEmail() throws Exception {
        lookup("TST-NOTAREALCD", email)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(TicketLookupService.NOT_FOUND_MESSAGE));
    }

    @Test
    void blankFieldsAreRejected() throws Exception {
        lookup("", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ticketCode").exists())
                .andExpect(jsonPath("$.fieldErrors.contact").exists());
    }

    private ResultActions lookup(String ticketCode, String contact) throws Exception {
        return mvc.perform(post("/api/tickets/lookup")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"ticketCode": "%s", "contact": "%s"}
                        """.formatted(ticketCode, contact)));
    }
}
