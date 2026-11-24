package com.eventcheckin.features.registration;

import java.util.EnumSet;
import java.util.Set;

public enum RegistrationStatus {
    CONFIRMED,
    CHECKED_IN,
    WAITLISTED,
    CANCELLED;

    /** Capacity counts Confirmed and Checked in only. */
    public static final Set<RegistrationStatus> COUNTS_TOWARD_CAPACITY = EnumSet.of(CONFIRMED, CHECKED_IN);
}
