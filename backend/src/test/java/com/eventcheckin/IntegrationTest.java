package com.eventcheckin;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;

/**
 * Base for tests that run the whole app against a real embedded PostgreSQL
 * (Flyway migrations + demo seed data), with MockMvc for HTTP calls.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
public abstract class IntegrationTest {
}
