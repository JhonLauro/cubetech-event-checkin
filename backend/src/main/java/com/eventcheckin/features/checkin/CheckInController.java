package com.eventcheckin.features.checkin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.eventcheckin.features.auth.StaffPrincipal;

import jakarta.validation.Valid;

/** Staff only (under /api/staff). Always answers 200 with one clear result for the door screen. */
@RestController
public class CheckInController {

    private final CheckInService checkInService;

    public CheckInController(CheckInService checkInService) {
        this.checkInService = checkInService;
    }

    @PostMapping("/api/staff/events/{eventId}/checkins")
    public CheckInResult checkIn(@PathVariable Long eventId,
                                 @Valid @RequestBody CheckInRequest request,
                                 @AuthenticationPrincipal StaffPrincipal staff) {
        return checkInService.checkIn(eventId, request.ticketCode(), staff.id());
    }
}
