package com.eventcheckin.features.audit;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventcheckin.features.auth.StaffUser;
import com.eventcheckin.features.auth.StaffUserRepository;
import com.eventcheckin.shared.time.CebuTime;

/**
 * Records key staff actions (event created or edited, registration cancelled, waitlist promotion,
 * check-in, undo check-in) and reads them back as an activity list.
 */
@Service
public class AuditService {

    public static final String EVENT_CREATED = "EVENT_CREATED";
    public static final String EVENT_UPDATED = "EVENT_UPDATED";
    public static final String REGISTRATION_CANCELLED = "REGISTRATION_CANCELLED";
    public static final String WAITLIST_PROMOTED = "WAITLIST_PROMOTED";
    public static final String CHECK_IN = "CHECK_IN";
    public static final String CHECK_IN_UNDONE = "CHECK_IN_UNDONE";

    private final AuditLogRepository logs;
    private final StaffUserRepository staffUsers;
    private final Clock clock;

    public AuditService(AuditLogRepository logs, StaffUserRepository staffUsers, Clock clock) {
        this.logs = logs;
        this.staffUsers = staffUsers;
        this.clock = clock;
    }

    /** Saves in the caller's transaction, so the log entry and the change succeed or fail together. */
    public void record(Long staffUserId, Long eventId, String action, String targetType, Long targetId,
                       String details) {
        logs.save(new AuditLog(staffUserId, eventId, action, targetType, targetId, details, clock.instant()));
    }

    /** The latest actions for one event, newest first, with the staff member's name. */
    @Transactional(readOnly = true)
    public List<ActivityView> forEvent(Long eventId) {
        List<AuditLog> entries = logs.findTop30ByEventIdOrderByCreatedAtDescIdDesc(eventId);
        Map<Long, String> names = staffUsers.findAllById(entries.stream()
                        .map(AuditLog::getStaffUserId).filter(id -> id != null).distinct().toList())
                .stream().collect(Collectors.toMap(StaffUser::getId, StaffUser::getName, (a, b) -> a));
        Function<Long, String> who = id -> id == null ? "Attendee" : names.getOrDefault(id, "Staff");
        return entries.stream()
                .map(e -> new ActivityView(e.getId(), e.getAction(), who.apply(e.getStaffUserId()),
                        e.getDetails(), CebuTime.dateTimeLabel(e.getCreatedAt())))
                .toList();
    }

    public record ActivityView(Long id, String action, String by, String details, String at) {
    }
}
