package com.eventcheckin.shared.time;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.eventcheckin.shared.config.TimeConfig;

/**
 * Formats instants for display in Cebu time (Asia/Manila), 12-hour clock with AM/PM.
 * The server formats labels so every phone shows the same Cebu time, whatever its own time zone.
 */
public final class CebuTime {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private CebuTime() {
    }

    public static OffsetDateTime toOffset(Instant instant) {
        return instant == null ? null : instant.atZone(TimeConfig.CEBU).toOffsetDateTime();
    }

    /** e.g. "Tue, Nov 24, 2026" */
    public static String dateLabel(Instant instant) {
        return DATE.format(instant.atZone(TimeConfig.CEBU));
    }

    /** e.g. "9:00 AM" */
    public static String timeLabel(Instant instant) {
        return TIME.format(instant.atZone(TimeConfig.CEBU));
    }

    /** e.g. "Tue, Nov 24, 2026 · 9:05 PM" */
    public static String dateTimeLabel(Instant instant) {
        ZonedDateTime cebu = instant.atZone(TimeConfig.CEBU);
        return DATE.format(cebu) + " · " + TIME.format(cebu);
    }
}
