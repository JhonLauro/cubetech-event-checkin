package com.eventcheckin.features.auth;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import com.eventcheckin.IntegrationTest;

class StaffAuthTest extends IntegrationTest {

    @Autowired MockMvc mvc;

    @Test
    void staffPagesAreBlockedWhenSignedOut() throws Exception {
        mvc.perform(get("/api/staff/events"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void organizerCanSignInAndOpenStaffPages() throws Exception {
        MockHttpSession session = signIn("organizer", "Organizer@2026");

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("organizer"))
                .andExpect(jsonPath("$.role").value("ORGANIZER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mvc.perform(get("/api/staff/events").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title").value(hasItem("UX Basics Workshop"))); // staff also see drafts
    }

    @Test
    void doorStaffCanSignIn() throws Exception {
        MockHttpSession session = signIn("door", "DoorStaff@2026");
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(jsonPath("$.role").value("DOOR_STAFF"));
    }

    @Test
    void wrongPasswordIsRejectedWithAFriendlyMessage() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                        .param("username", "organizer").param("password", "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Wrong username or password."));
    }

    @Test
    void unknownUserGetsTheSameMessageAsWrongPassword() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                        .param("username", "nobody").param("password", "whatever"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Wrong username or password."));
    }

    @Test
    void signInWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .param("username", "organizer").param("password", "Organizer@2026"))
                .andExpect(status().isForbidden());
    }

    @Test
    void signOutEndsTheSession() throws Exception {
        MockHttpSession session = signIn("organizer", "Organizer@2026");

        mvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/staff/events").session(session))
                .andExpect(status().isUnauthorized());
    }

    private MockHttpSession signIn(String username, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf())
                        .param("username", username).param("password", password))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession();
    }
}
