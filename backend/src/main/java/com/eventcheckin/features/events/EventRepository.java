package com.eventcheckin.features.events;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByStatusInOrderByStartsAtAsc(Collection<EventStatus> statuses);

    Optional<Event> findByTitle(String title);

    /**
     * Loads the event with a row lock (SELECT ... FOR UPDATE). Requests that change an event's
     * spots take this lock first, so they run one at a time per event and the capacity check
     * cannot be beaten by two requests arriving together.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id")
    Optional<Event> findByIdForUpdate(@Param("id") Long id);
}
