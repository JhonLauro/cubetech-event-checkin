-- Event Registration with QR Check-in: core schema.
-- All timestamps are timestamptz (stored in UTC, shown in Asia/Manila by the app).

CREATE TABLE staff_users (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,            -- bcrypt, never plain text
    role          VARCHAR(20)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT staff_users_role_check CHECK (role IN ('ORGANIZER', 'DOOR_STAFF'))
);

CREATE TABLE events (
    id          BIGSERIAL PRIMARY KEY,
    code_prefix VARCHAR(5)   NOT NULL,              -- ticket code prefix, e.g. CDM
    title       VARCHAR(150) NOT NULL,
    description TEXT         NOT NULL DEFAULT '',
    venue       VARCHAR(200) NOT NULL,
    starts_at   TIMESTAMPTZ  NOT NULL,
    ends_at     TIMESTAMPTZ  NOT NULL,
    capacity    INTEGER      NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT events_capacity_check CHECK (capacity >= 1),
    CONSTRAINT events_time_check     CHECK (ends_at > starts_at),
    CONSTRAINT events_status_check   CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED'))
);

CREATE INDEX events_status_starts_idx ON events (status, starts_at);

CREATE TABLE registrations (
    id             BIGSERIAL PRIMARY KEY,
    event_id       BIGINT       NOT NULL REFERENCES events (id),
    full_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(254) NOT NULL,
    mobile         VARCHAR(11)  NOT NULL,
    ticket_code    VARCHAR(40)  NOT NULL UNIQUE,
    status         VARCHAR(20)  NOT NULL,
    registered_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    checked_in_at  TIMESTAMPTZ,
    checked_in_by  BIGINT REFERENCES staff_users (id),
    cancelled_at   TIMESTAMPTZ,
    promoted_at    TIMESTAMPTZ,
    CONSTRAINT registrations_status_check
        CHECK (status IN ('CONFIRMED', 'CHECKED_IN', 'WAITLISTED', 'CANCELLED')),
    CONSTRAINT registrations_mobile_check CHECK (mobile ~ '^09[0-9]{9}$'),
    CONSTRAINT registrations_checkin_check
        CHECK ((status = 'CHECKED_IN') = (checked_in_at IS NOT NULL))
);

-- One active registration per email per event. Cancelled rows do not block re-registering.
-- Enforced by the database, so it holds even if two requests arrive at the same time.
CREATE UNIQUE INDEX registrations_one_active_email_per_event
    ON registrations (event_id, lower(email))
    WHERE status <> 'CANCELLED';

CREATE INDEX registrations_event_status_idx ON registrations (event_id, status);

CREATE TABLE audit_logs (
    id            BIGSERIAL PRIMARY KEY,
    staff_user_id BIGINT       REFERENCES staff_users (id),
    action        VARCHAR(40)  NOT NULL,
    target_type   VARCHAR(30)  NOT NULL,
    target_id     BIGINT       NOT NULL,
    details       VARCHAR(500),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX audit_logs_created_idx ON audit_logs (created_at DESC);
