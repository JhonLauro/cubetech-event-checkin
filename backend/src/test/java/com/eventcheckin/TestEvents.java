package com.eventcheckin;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventRepository;
import com.eventcheckin.features.events.EventStatus;
import com.eventcheckin.shared.config.TimeConfig;

/** Creates fresh events for a single test, so tests never depend on each other's data. */
@Component
public class TestEvents {

    private final EventRepository events;

    public TestEvents(EventRepository events) {
        this.events = events;
    }

    /**
     * A published event held today in Cebu (12:01 AM to 11:59 PM), so it is open for
     * registration and it is the event day for check-in, whatever time the tests run.
     */
    public Event open(int capacity) {
        LocalDate today = LocalDate.now(TimeConfig.CEBU);
        Instant start = today.atTime(LocalTime.of(0, 1)).atZone(TimeConfig.CEBU).toInstant();
        Instant end = today.atTime(LocalTime.of(23, 59)).atZone(TimeConfig.CEBU).toInstant();
        return save(capacity, EventStatus.PUBLISHED, start, end);
    }

    /** An event starting at {@code startsAt} and lasting six hours. */
    public Event create(int capacity, EventStatus status, Instant startsAt) {
        return save(capacity, status, startsAt, startsAt.plus(Duration.ofHours(6)));
    }

    private Event save(int capacity, EventStatus status, Instant start, Instant end) {
        return events.save(new Event("TST", "Test event " + UUID.randomUUID(), "For tests.", "Test venue",
                start, end, capacity, status));
    }

    public static String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@example.com";
    }
}
