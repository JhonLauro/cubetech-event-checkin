package com.eventcheckin.features.events;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import com.eventcheckin.IntegrationTest;

class EventControllerTest extends IntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired EventRepository events;

    @Test
    void listShowsPublishedEventsAndHidesDrafts() throws Exception {
        mvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title").value(hasItem("Cebu Dev Meetup 2026")))
                .andExpect(jsonPath("$[*].title").value(not(hasItem("UX Basics Workshop"))));
    }

    @Test
    void endedEventsAreMarkedEndedAndListedLast() throws Exception {
        mvc.perform(get("/api/events"))
                .andExpect(jsonPath("$[-1].title").value("Cebu Hack Night"))
                .andExpect(jsonPath("$[-1].availability").value("ENDED"))
                .andExpect(jsonPath("$[-1].canRegister").value(false));
    }

    @Test
    void fullEventShowsFullAndCannotRegister() throws Exception {
        Long fullId = events.findByTitle("Cebu Startup Night").orElseThrow().getId();

        mvc.perform(get("/api/events/{id}", fullId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availability").value("FULL"))
                .andExpect(jsonPath("$.spotsLeft").value(0))
                .andExpect(jsonPath("$.canRegister").value(false));
    }

    @Test
    void detailsShowCebuTimeIn12HourFormat() throws Exception {
        Long meetupId = events.findByTitle("Cebu Dev Meetup 2026").orElseThrow().getId();

        mvc.perform(get("/api/events/{id}", meetupId))
                .andExpect(jsonPath("$.capacity").value(30))
                .andExpect(jsonPath("$.venue").value("Ayala Center Cebu, Function Room 2"))
                .andExpect(jsonPath("$.timeLabel").value("8:00 AM – 11:30 PM"))
                .andExpect(jsonPath("$.startsAt").value(endsWith("+08:00")));
    }

    @Test
    void draftAndUnknownEventsAreNotFound() throws Exception {
        Long draftId = events.findByTitle("UX Basics Workshop").orElseThrow().getId();

        mvc.perform(get("/api/events/{id}", draftId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/events/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/events/abc")).andExpect(status().isNotFound());
    }
}
