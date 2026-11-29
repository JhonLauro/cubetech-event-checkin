package com.eventcheckin.features.checkin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A ticket code typed by staff or by a USB/phone QR scanner. */
public record CheckInRequest(
        @NotBlank(message = "Enter or scan a ticket code.")
        @Size(max = 60, message = "Ticket code is too long.")
        String ticketCode) {
}
