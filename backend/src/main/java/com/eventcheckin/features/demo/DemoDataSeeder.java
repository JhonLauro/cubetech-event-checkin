package com.eventcheckin.features.demo;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.eventcheckin.features.auth.StaffRole;
import com.eventcheckin.features.auth.StaffUser;
import com.eventcheckin.features.auth.StaffUserRepository;
import com.eventcheckin.features.events.Event;
import com.eventcheckin.features.events.EventRepository;
import com.eventcheckin.features.events.EventStatus;
import com.eventcheckin.features.registration.Registration;
import com.eventcheckin.features.registration.RegistrationRepository;
import com.eventcheckin.features.registration.RegistrationStatus;
import com.eventcheckin.features.registration.TicketCodeGenerator;
import com.eventcheckin.shared.config.TimeConfig;

/**
 * Loads demo data on startup so reviewers can test right away.
 *
 * <ul>
 *   <li>Two staff accounts (an Organizer and a Door staff), with bcrypt-hashed passwords.</li>
 *   <li>Cebu Dev Meetup 2026 (capacity 30), held <b>today</b>, so check-in works on the event day.</li>
 *   <li>A full event with a waitlist, a later event, a draft and an ended event.</li>
 * </ul>
 *
 * Events are created once. On every later startup, the "today" and "tomorrow" demo events
 * are moved back to today and tomorrow if their date has passed, so the deployed demo keeps
 * working after the review date. Turn this off with {@code APP_DEMO_SEED=false}.
 */
@Component
@ConditionalOnProperty(name = "app.demo.seed", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    static final String MEETUP = "Cebu Dev Meetup 2026";
    static final String STARTUP_NIGHT = "Cebu Startup Night";
    static final String CLOUD_SUMMIT = "Cebu Cloud Summit 2026";
    static final String UX_WORKSHOP = "UX Basics Workshop";
    static final String HACK_NIGHT = "Cebu Hack Night";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final StaffUserRepository staffUsers;
    private final TicketCodeGenerator ticketCodes;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String organizerPassword;
    private final String doorStaffPassword;

    public DemoDataSeeder(EventRepository events,
                          RegistrationRepository registrations,
                          StaffUserRepository staffUsers,
                          TicketCodeGenerator ticketCodes,
                          PasswordEncoder passwordEncoder,
                          Clock clock,
                          @Value("${app.demo.organizer-password:Organizer@2026}") String organizerPassword,
                          @Value("${app.demo.door-staff-password:DoorStaff@2026}") String doorStaffPassword) {
        this.events = events;
        this.registrations = registrations;
        this.staffUsers = staffUsers;
        this.ticketCodes = ticketCodes;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.organizerPassword = organizerPassword;
        this.doorStaffPassword = doorStaffPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedStaff();
        if (events.count() == 0) {
            seedEvents();
            log.info("Demo events created.");
        } else {
            keepDemoEventsCurrent();
        }
    }

    private void seedStaff() {
        if (!staffUsers.existsByUsername("organizer")) {
            staffUsers.save(new StaffUser("Demo Organizer", "organizer",
                    passwordEncoder.encode(organizerPassword), StaffRole.ORGANIZER));
        }
        if (!staffUsers.existsByUsername("door")) {
            staffUsers.save(new StaffUser("Demo Door Staff", "door",
                    passwordEncoder.encode(doorStaffPassword), StaffRole.DOOR_STAFF));
        }
    }

    private void seedEvents() {
        LocalDate today = LocalDate.now(clock);

        Event meetup = events.save(new Event("CDM", MEETUP,
                "A meetup for Cebu developers: short talks on web, mobile and cloud, "
                        + "then open networking. Bring your laptop and your questions.",
                "Ayala Center Cebu, Function Room 2",
                at(today, 8, 0), at(today, 23, 30), 30, EventStatus.PUBLISHED));
        addConfirmed(meetup, "Maria Santos", "maria.santos@example.com", "09171234501");
        addConfirmed(meetup, "Paolo Reyes", "paolo.reyes@example.com", "09171234502");
        addConfirmed(meetup, "Andrea Lim", "andrea.lim@example.com", "09171234503");

        Event startupNight = events.save(new Event("CSN", STARTUP_NIGHT,
                "Founders share what worked and what failed in their first year. "
                        + "This event is full to show the Full state and the waitlist.",
                "Cebu IT Park, The Walk, Lobby Hall",
                at(today.plusDays(1), 18, 0), at(today.plusDays(1), 21, 0), 5, EventStatus.PUBLISHED));
        String[][] fullList = {
                {"Carlo Mendoza", "carlo.mendoza@example.com", "09181234501"},
                {"Bea Villanueva", "bea.villanueva@example.com", "09181234502"},
                {"Jerome Tan", "jerome.tan@example.com", "09181234503"},
                {"Kristine Uy", "kristine.uy@example.com", "09181234504"},
                {"Miguel Navarro", "miguel.navarro@example.com", "09181234505"},
        };
        for (String[] person : fullList) {
            addConfirmed(startupNight, person[0], person[1], person[2]);
        }
        addWithStatus(startupNight, "Liza Ramos", "liza.ramos@example.com", "09181234506",
                RegistrationStatus.WAITLISTED);
        addWithStatus(startupNight, "Nico Fernandez", "nico.fernandez@example.com", "09181234507",
                RegistrationStatus.WAITLISTED);

        events.save(new Event("CCS", CLOUD_SUMMIT,
                "A half-day summit on cloud basics, deployment and cost control for small teams.",
                "Waterfront Cebu City Hotel, Grand Ballroom",
                at(today.plusDays(14), 13, 0), at(today.plusDays(14), 17, 0), 50, EventStatus.PUBLISHED));

        events.save(new Event("UXW", UX_WORKSHOP,
                "Hands-on workshop on wireframes and usability testing. Still being planned.",
                "CIT-U, Cebu City",
                at(today.plusDays(21), 9, 0), at(today.plusDays(21), 12, 0), 25, EventStatus.DRAFT));

        events.save(new Event("CHN", HACK_NIGHT,
                "An evening of building small projects together. This event has already ended.",
                "Cebu IT Park, Co-working Hub",
                at(today.minusDays(3), 18, 0), at(today.minusDays(3), 22, 0), 40, EventStatus.PUBLISHED));
    }

    /** Moves the demo events that must stay "today" and "tomorrow" if their day has passed. */
    private void keepDemoEventsCurrent() {
        LocalDate today = LocalDate.now(clock);
        moveToDayIfPast(MEETUP, today);
        moveToDayIfPast(STARTUP_NIGHT, today.plusDays(1));
    }

    private void moveToDayIfPast(String title, LocalDate targetDay) {
        events.findByTitle(title).ifPresent(event -> {
            LocalDate eventDay = event.getStartsAt().atZone(TimeConfig.CEBU).toLocalDate();
            if (eventDay.isBefore(LocalDate.now(clock))) {
                long days = ChronoUnit.DAYS.between(eventDay, targetDay);
                event.reschedule(event.getStartsAt().plus(days, ChronoUnit.DAYS),
                        event.getEndsAt().plus(days, ChronoUnit.DAYS));
                log.info("Moved demo event '{}' to {}.", title, targetDay);
            }
        });
    }

    private void addConfirmed(Event event, String name, String email, String mobile) {
        addWithStatus(event, name, email, mobile, RegistrationStatus.CONFIRMED);
    }

    private void addWithStatus(Event event, String name, String email, String mobile,
                               RegistrationStatus status) {
        registrations.save(new Registration(event.getId(), name, email, mobile,
                ticketCodes.newCode(event.getCodePrefix()), status, Instant.now(clock)));
    }

    private static Instant at(LocalDate day, int hour, int minute) {
        return day.atTime(LocalTime.of(hour, minute)).atZone(TimeConfig.CEBU).toInstant();
    }
}
