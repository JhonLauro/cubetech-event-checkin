package com.eventcheckin;

import java.io.IOException;

import org.springframework.boot.SpringApplication;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/**
 * Runs the app locally on a throwaway embedded PostgreSQL, so no database setup is needed
 * for development: {@code ./mvnw spring-boot:test-run}.
 * Data is lost when the app stops. For a real database, run {@code ./mvnw spring-boot:run}
 * with DB_URL, DB_USERNAME and DB_PASSWORD set in backend/.env.
 */
public final class LocalDevApplication {

    private LocalDevApplication() {
    }

    public static void main(String[] args) throws IOException {
        EmbeddedPostgres postgres = EmbeddedPostgres.builder().start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                postgres.close();
            } catch (IOException ignored) {
                // best effort on shutdown
            }
        }));

        System.setProperty("DB_URL", postgres.getJdbcUrl("postgres", "postgres"));
        System.setProperty("DB_USERNAME", "postgres");
        System.setProperty("DB_PASSWORD", "postgres");

        SpringApplication.run(EventCheckinApplication.class, args);
    }
}
