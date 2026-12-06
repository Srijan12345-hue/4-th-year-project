package com.example.demo.security;

import com.example.demo.analytics.AuditLogService;
import com.example.demo.common.BadRequestException;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EntryLogService {

    private final EntryLogRepository repository;
    private final AuditLogService auditLog;

    public EntryLogService(EntryLogRepository repository, AuditLogService auditLog) {
        this.repository = repository;
        this.auditLog = auditLog;
    }

    /** Record a check-in or check-out event. */
    @Transactional
    public EntryLog record(String action, String gate, String purpose, String ipAddress, User user) {
        if (action == null || action.isBlank()) {
            throw new BadRequestException("An action (CHECK_IN or CHECK_OUT) is required");
        }
        if (!action.equals("CHECK_IN") && !action.equals("CHECK_OUT")) {
            throw new BadRequestException("Action must be either CHECK_IN or CHECK_OUT");
        }
        EntryLog log = new EntryLog();
        log.setAction(action);
        log.setGate(gate);
        log.setPurpose(purpose);
        log.setIpAddress(ipAddress);
        if (user != null) {
            log.setUserId(user.getId());
            log.setUserEmail(user.getEmail());
            log.setUserRole(user.getRole().name());
        }
        EntryLog saved = repository.save(log);
        auditLog.record(user, "ENTRY_" + action, "security", "Entry " + action + " at " + gate, ipAddress);
        return saved;
    }

    /** List recent entries (last N). */
    @Transactional(readOnly = true)
    public List<EntryLog> recent(int limit) {
        return repository.findRecentEntries(limit);
    }

    /** List entries for a specific user. */
    @Transactional(readOnly = true)
    public List<EntryLog> byUser(String email) {
        return repository.findByUserEmailOrderByTimestampDesc(email);
    }

    /** List entries at a gate within a time range. */
    @Transactional(readOnly = true)
    public List<EntryLog> byGate(String gate, LocalDateTime from, LocalDateTime to) {
        return repository.findByGateAndTimestampBetweenOrderByTimestampDesc(gate, from, to);
    }
}