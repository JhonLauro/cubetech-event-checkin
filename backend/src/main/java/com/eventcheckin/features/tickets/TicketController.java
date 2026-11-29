package com.eventcheckin.features.tickets;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
public class TicketController {

    private final TicketLookupService lookupService;

    public TicketController(TicketLookupService lookupService) {
        this.lookupService = lookupService;
    }

    /** Find a ticket again with ticket code + email (or mobile). */
    @PostMapping("/api/tickets/lookup")
    public TicketView lookup(@Valid @RequestBody TicketLookupRequest request) {
        return lookupService.lookup(request);
    }

    /** Cancel your own registration with ticket code + email (or mobile). */
    @PostMapping("/api/tickets/cancel")
    public TicketView cancel(@Valid @RequestBody TicketLookupRequest request) {
        return lookupService.cancel(request);
    }
}
