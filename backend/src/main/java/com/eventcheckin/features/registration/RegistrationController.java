package com.eventcheckin.features.registration;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.eventcheckin.features.tickets.TicketView;

import jakarta.validation.Valid;

@RestController
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    /** Registers an attendee and returns their ticket. */
    @PostMapping("/api/events/{eventId}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketView register(@PathVariable Long eventId, @Valid @RequestBody RegisterRequest request) {
        return registrationService.register(eventId, request);
    }
}
