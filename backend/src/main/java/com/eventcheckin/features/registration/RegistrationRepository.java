package com.eventcheckin.features.registration;

import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    long countByEventIdAndStatusIn(Long eventId, Collection<RegistrationStatus> statuses);
}
