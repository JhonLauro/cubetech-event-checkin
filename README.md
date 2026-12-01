# Event Registration & QR Check-in

A full-stack event registration, ticketing, waitlist, and QR check-in web application built with **Spring Boot 3 (Java 17)**, **PostgreSQL + Flyway**, and **React + Vite**, organized using **vertical slice architecture**.

---

## Tech Stack

- **Backend:** Java 17, Spring Boot 3.5.16 (Web, Data JPA, Validation, Security), Flyway, PostgreSQL
- **Frontend:** React 19, React Router 7, Vite 6, `qrcode`
- **Tests:** JUnit / Spring Boot Test with Zonky Embedded PostgreSQL (no Docker required)

---

## Project Structure

```text
cubetech-event-checkin/
├── backend/
│   ├── src/main/java/com/eventcheckin/
│   │   ├── features/
│   │   │   ├── attendees/     # Attendee list, CSV export, activity log
│   │   │   ├── audit/         # Audit logging service & repository
│   │   │   ├── auth/          # Staff authentication & roles (ORGANIZER, DOOR_STAFF)
│   │   │   ├── checkin/       # QR / ticket code check-in & undo
│   │   │   ├── demo/          # Startup demo data seeder
│   │   │   ├── events/        # Public event listing & staff event management
│   │   │   ├── registration/  # Registration, waitlist, cancellation, promotion
│   │   │   └── tickets/       # Ticket lookup & QR display
│   │   └── shared/            # Security config, time config (Asia/Manila), error handling
│   └── src/main/resources/db/migration/
│       ├── V1__create_schema.sql
│       └── V2__level2.sql
└── frontend/
    └── src/
        ├── features/          # Events, registration, tickets, check-in, staff, attendees
        └── shared/            # Layout, API hook, shared styles
```

---

## Local Setup

### Prerequisites
- **Java 17+**
- **Node.js 18+** and **npm**
- **PostgreSQL** (optional for local dev — see Option A below)

### 1. Start the Backend

**Option A: Zero-setup local dev (Embedded PostgreSQL)**
Runs an in-memory/throwaway PostgreSQL instance automatically (data resets on stop):
```bash
cd backend
./mvnw spring-boot:test-run
```
*(On Windows PowerShell: `.\mvnw.cmd spring-boot:test-run`)*

**Option B: Real PostgreSQL**
1. Copy `backend/.env.example` to `backend/.env` and fill in your `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
2. Run:
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```

The API runs on `http://localhost:8080`.

### 2. Start the Frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend runs on `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

### 3. Run Tests

```bash
cd backend
./mvnw test
```

Frontend lint & production build:
```bash
cd frontend
npm run lint
npm run build
```

---

## Demo Logins & Seeded Data

On startup (`APP_DEMO_SEED=true`, enabled by default), `DemoDataSeeder` creates two staff accounts and five sample events:

| Role | Username | Password | Permissions |
|---|---|---|---|
| **Organizer** | `organizer` | `Organizer@2026` | Full access: create/edit events, view dashboard & attendees, cancel/promote, export CSV, check in & undo |
| **Door Staff** | `door` | `DoorStaff@2026` | Check-in & undo check-in, view attendees & dashboard (cannot create/edit events, cancel, or promote) |

**Seeded Events:**
- **Cebu Dev Meetup 2026 (`CDM`)** — `PUBLISHED`, held today (`8:00 AM – 11:30 PM`), capacity 30 (3 confirmed)
- **Cebu Startup Night (`CSN`)** — `PUBLISHED`, tomorrow, capacity 5 (5 confirmed, 2 waitlisted)
- **Cebu Cloud Summit 2026 (`CCS`)** — `PUBLISHED`, +14 days, capacity 50
- **UX Basics Workshop (`UXW`)** — `DRAFT`, +21 days, capacity 25
- **Cebu Hack Night (`CHN`)** — `CLOSED` / ended

---

## Data Model

Managed via Flyway migrations (`V1__create_schema.sql`, `V2__level2.sql`). All timestamps are stored as `TIMESTAMPTZ` in UTC and displayed in `Asia/Manila`.

- **`staff_users`**: `id`, `name`, `username` (unique), `password_hash` (bcrypt), `role` (`ORGANIZER` | `DOOR_STAFF`), `created_at`
- **`events`**: `id`, `code_prefix`, `title`, `description`, `venue`, `starts_at`, `ends_at` (`ends_at > starts_at`), `capacity` (`>= 1`), `status` (`DRAFT` | `PUBLISHED` | `CLOSED`), `created_at`, `updated_at`
- **`registrations`**: `id`, `event_id` (FK), `full_name`, `email`, `mobile` (`^09[0-9]{9}$`), `ticket_code` (unique), `status` (`CONFIRMED` | `CHECKED_IN` | `WAITLISTED` | `CANCELLED`), `registered_at`, `checked_in_at`, `checked_in_by` (FK), `cancelled_at`, `promoted_at`
  - Partial unique index `registrations_one_active_email_per_event` enforces one active (non-cancelled) registration per email per event at the database level.
- **`audit_logs`**: `id`, `staff_user_id` (FK), `event_id` (FK), `action`, `target_type`, `target_id`, `details`, `created_at`

---

## Acceptance Checklist

### Level 1 — Core Registration & QR Check-in
| # | Requirement | Status | Notes |
|---|---|---|---|
| 01 | Public event listing (Published events only) | Pass | `EventControllerTest` |
| 02 | Event registration with validation & unique ticket code | Pass | `RegistrationControllerTest` |
| 03 | Duplicate email prevention per event & race-safe last-spot handling | Pass | `LastSpotRaceTest`, DB partial unique index |
| 04 | Ticket lookup & QR code generation for confirmed tickets | Pass | `TicketControllerTest` |
| 05 | Staff authentication (session cookie, bcrypt) | Pass | `StaffAuthTest` |
| 06 | QR / ticket code check-in (valid, already checked in, invalid) | Pass | `CheckInTest` |

### Level 2 — Event Management, Waitlist, Cancellations & Dashboard
| # | Requirement | Status | Notes |
|---|---|---|---|
| 07 | Organizer create & edit events (time & capacity validation, Draft/Published/Closed) | Pass | `Level2Test` |
| 08 | Waitlist when event is full (`#N` position, no QR code until promoted, manual promote) | Pass | `Level2Test` |
| 09 | Attendee & organizer cancellation (frees spot, blocks cancelling checked-in tickets) | Pass | `Level2Test` |
| 10 | Staff dashboard counts (capacity, confirmed, waitlisted, cancelled, checked-in, no-shows) & Excel-safe CSV export | Pass | `Level2Test`, `AttendeeListTest` |
| 11 | Undo check-in with audit/activity log | Pass | `Level2Test` |

### Additional Safeguards (Level 3 — 4 of 6 Complete)
| # | Requirement | Status | Notes |
|---|---|---|---|
| 12 | Camera QR scanning (auto-ready after ~2s, manual fallback) | Pass | `QrScanner.jsx` (`jsqr`) on `CheckInPage.jsx` |
| 13 | Concurrency / race safety on cancel vs. check-in & last-spot registration | Pass | Event row locks, atomic DB updates & `LastSpotRaceTest` |
| 16 | Role-based access control (`ORGANIZER` vs `DOOR_STAFF`) & audit logging | Pass | Server-enforced via Spring Security + `audit_logs` |
| 17 | HTTPS Deployment | Pass | Deployed on Render (`https://gatepass-event-checkin.onrender.com`) |
