package com.eventcheckin;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.eventcheckin.features.auth.StaffUserRepository;
import com.eventcheckin.features.events.EventRepository;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationStatus;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;

/**
 * Boots the whole app on a real (embedded) PostgreSQL, runs the Flyway migrations
 * and the demo seeder, and checks the seed data the acceptance checks rely on.
 */
@SpringBootTest
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
class EventCheckinApplicationTests {

    @Autowired EventRepository events;
    @Autowired RegistrationRepository registrations;
    @Autowired StaffUserRepository staffUsers;

    @Test
    void seedsDemoMeetupFullEventAndStaff() {
        var meetup = events.findByTitle("Cebu Dev Meetup 2026").orElseThrow();
        assertThat(meetup.getCapacity()).isEqualTo(30);

        var full = events.findByTitle("Cebu Startup Night").orElseThrow();
        long taken = registrations.countByEventIdAndStatusIn(
                full.getId(), RegistrationStatus.COUNTS_TOWARD_CAPACITY);
        assertThat(taken).isEqualTo(full.getCapacity());

        var organizer = staffUsers.findByUsername("organizer").orElseThrow();
        assertThat(organizer.getPasswordHash()).startsWith("$2").doesNotContain("Organizer@2026");
    }
}
