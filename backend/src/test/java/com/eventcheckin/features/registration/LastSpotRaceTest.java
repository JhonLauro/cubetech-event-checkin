package com.eventcheckin.features.registration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.eventcheckin.IntegrationTest;
import com.eventcheckin.TestEvents;
import com.eventcheckin.features.events.Event;
import com.eventcheckin.shared.error.ConflictException;

/**
 * Many people press Register for the last spot at the same moment: exactly one gets it.
 * This works because the service locks the event row before counting spots.
 */
class LastSpotRaceTest extends IntegrationTest {

    @Autowired RegistrationService registrationService;
    @Autowired RegistrationRepository registrations;
    @Autowired TestEvents testEvents;

    @Test
    void onlyOneOfManySimultaneousRegistrationsGetsTheLastSpot() throws Exception {
        Event event = testEvents.open(1);
        int people = 8;
        CountDownLatch startTogether = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(people);

        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < people; i++) {
            String email = TestEvents.uniqueEmail();
            Callable<String> attempt = () -> {
                startTogether.await();
                try {
                    registrationService.register(event.getId(),
                            new RegisterRequest("Racer", email, "09171234567"));
                    return "OK";
                } catch (ConflictException ex) {
                    return ex.getCode();
                }
            };
            results.add(pool.submit(attempt));
        }
        startTogether.countDown();

        List<String> outcomes = new ArrayList<>();
        for (Future<String> result : results) {
            outcomes.add(result.get());
        }
        pool.shutdown();

        assertThat(outcomes).filteredOn("OK"::equals).hasSize(1);
        assertThat(outcomes).filteredOn("EVENT_FULL"::equals).hasSize(people - 1);
        assertThat(registrations.countByEventIdAndStatusIn(event.getId(),
                RegistrationStatus.COUNTS_TOWARD_CAPACITY)).isEqualTo(1);
    }
}
