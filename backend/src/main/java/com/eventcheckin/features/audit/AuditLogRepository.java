package com.eventcheckin.features.audit;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop30ByEventIdOrderByCreatedAtDescIdDesc(Long eventId);

    List<AuditLog> findByTargetTypeAndTargetIdOrderByCreatedAtAsc(String targetType, Long targetId);
}
