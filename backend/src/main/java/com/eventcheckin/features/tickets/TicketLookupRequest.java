package com.eventcheckin.features.tickets;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Ticket code plus the email or mobile number used when registering.
 * Sent as a POST body so the email never appears in a URL or server log.
 */
public record TicketLookupRequest(

        @NotBlank(message = "Enter your ticket code.")
        @Size(max = 40, message = "Ticket code is too long.")
        String ticketCode,

        @NotBlank(message = "Enter the email or mobile number you registered with.")
        @Size(max = 254, message = "This is too long.")
        String contact) {
}
