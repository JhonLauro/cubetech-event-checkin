package com.eventcheckin.features.registration;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "registrations")
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private Long eventId;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 11)
    private String mobile;

    @Column(name = "ticket_code", nullable = false, unique = true, length = 40)
    private String ticketCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegistrationStatus status;

    @Column(name = "registered_at", nullable = false, updatable = false)
    private Instant registeredAt;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(name = "checked_in_by")
    private Long checkedInBy;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "promoted_at")
    private Instant promotedAt;

    protected Registration() {
        // for JPA
    }

    public Registration(Long eventId, String fullName, String email, String mobile,
                        String ticketCode, RegistrationStatus status, Instant registeredAt) {
        this.eventId = eventId;
        this.fullName = fullName;
        this.email = email;
        this.mobile = mobile;
        this.ticketCode = ticketCode;
        this.status = status;
        this.registeredAt = registeredAt;
    }

    public void markCheckedIn(Instant at, Long staffUserId) {
        this.status = RegistrationStatus.CHECKED_IN;
        this.checkedInAt = at;
        this.checkedInBy = staffUserId;
    }

    /** Moves a waitlisted person to a confirmed spot. */
    void promote(Instant at) {
        this.status = RegistrationStatus.CONFIRMED;
        this.promotedAt = at;
    }

    /** Reverses a mistaken check-in so the ticket can be scanned again. */
    void undoCheckIn() {
        this.status = RegistrationStatus.CONFIRMED;
        this.checkedInAt = null;
        this.checkedInBy = null;
    }

    public Long getId() { return id; }
    public Long getEventId() { return eventId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getMobile() { return mobile; }
    public String getTicketCode() { return ticketCode; }
    public RegistrationStatus getStatus() { return status; }
    public Instant getRegisteredAt() { return registeredAt; }
    public Instant getCheckedInAt() { return checkedInAt; }
    public Long getCheckedInBy() { return checkedInBy; }
    public Instant getCancelledAt() { return cancelledAt; }
    public Instant getPromotedAt() { return promotedAt; }
}
