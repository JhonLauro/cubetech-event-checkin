-- Level 2: audit entries can belong to an event (for the event's activity list),
-- and the waitlist is read in registration order.

ALTER TABLE audit_logs ADD COLUMN event_id BIGINT REFERENCES events (id);

CREATE INDEX audit_logs_event_idx ON audit_logs (event_id, created_at DESC);

CREATE INDEX registrations_waitlist_idx
    ON registrations (event_id, registered_at, id)
    WHERE status = 'WAITLISTED';
