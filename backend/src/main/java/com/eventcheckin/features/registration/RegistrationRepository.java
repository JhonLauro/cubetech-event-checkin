package com.eventcheckin.features.registration;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    long countByEventIdAndStatusIn(Long eventId, Collection<RegistrationStatus> statuses);

    boolean existsByTicketCode(String ticketCode);

    Optional<Registration> findByTicketCode(String ticketCode);

    List<Registration> findByEventIdOrderByRegisteredAtAscIdAsc(Long eventId);

    @Query("select r.eventId from Registration r where r.id = :id")
    Optional<Long> findEventIdById(@Param("id") Long id);

    /** The person at the front of the waitlist. */
    Optional<Registration> findFirstByEventIdAndStatusOrderByRegisteredAtAscIdAsc(Long eventId,
                                                                                  RegistrationStatus status);

    /** How many waitlisted people registered before this one (position = this + 1). */
    @Query("""
            select count(r) from Registration r
            where r.eventId = :eventId
              and r.status = com.eventcheckin.features.registration.RegistrationStatus.WAITLISTED
              and (r.registeredAt < :registeredAt or (r.registeredAt = :registeredAt and r.id < :id))
            """)
    long countWaitlistedAhead(@Param("eventId") Long eventId, @Param("registeredAt") Instant registeredAt,
                              @Param("id") Long id);

    /** True when this email already has a non-cancelled registration for the event (case-insensitive). */
    @Query("""
            select count(r) > 0 from Registration r
            where r.eventId = :eventId and lower(r.email) = lower(:email)
              and r.status <> com.eventcheckin.features.registration.RegistrationStatus.CANCELLED
            """)
    boolean existsActiveByEventIdAndEmail(@Param("eventId") Long eventId, @Param("email") String email);

    /** Spots taken (Confirmed + Checked in) for several events in one query. */
    @Query("""
            select r.eventId as eventId, count(r) as taken
            from Registration r
            where r.eventId in :eventIds and r.status in :statuses
            group by r.eventId
            """)
    List<EventCount> countByEventIds(@Param("eventIds") Collection<Long> eventIds,
                                     @Param("statuses") Collection<RegistrationStatus> statuses);

    /**
     * Checks a ticket in only if it is still Confirmed, in one atomic UPDATE.
     * Returns 1 if this call checked it in, 0 if it was not Confirmed (for example another
     * staff phone checked it in a moment earlier). Two scans can never both succeed.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Registration r
            set r.status = com.eventcheckin.features.registration.RegistrationStatus.CHECKED_IN,
                r.checkedInAt = :at, r.checkedInBy = :staffUserId
            where r.id = :id and r.status = com.eventcheckin.features.registration.RegistrationStatus.CONFIRMED
            """)
    int checkInIfConfirmed(@Param("id") Long id, @Param("at") Instant at, @Param("staffUserId") Long staffUserId);

    /**
     * Cancels only if still Confirmed or Waitlisted, in one atomic UPDATE, so a cancel and a
     * check-in arriving together can never both succeed. Returns 1 if this call cancelled it.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Registration r
            set r.status = com.eventcheckin.features.registration.RegistrationStatus.CANCELLED,
                r.cancelledAt = :at
            where r.id = :id
              and r.status in (com.eventcheckin.features.registration.RegistrationStatus.CONFIRMED,
                               com.eventcheckin.features.registration.RegistrationStatus.WAITLISTED)
            """)
    int cancelIfActive(@Param("id") Long id, @Param("at") Instant at);

    /** Registrations per event and status, for staff overviews. */
    @Query("""
            select r.eventId as eventId, r.status as status, count(r) as total
            from Registration r
            group by r.eventId, r.status
            """)
    List<EventStatusCount> countAllByEventAndStatus();

    interface EventStatusCount {
        Long getEventId();
        RegistrationStatus getStatus();
        long getTotal();
    }

    interface EventCount {
        Long getEventId();
        long getTaken();
    }
}
