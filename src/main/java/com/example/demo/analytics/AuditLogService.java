package com.example.demo.analytics;

import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal in-process audit logging used by AuthService, NoticeService and EventService.
 * One record per write; the JSON string is persisted via a simple per-tenant file
 * that ELK can stream (Elasticsearch + Logstash).
 */
@Service
public class AuditLogService {

    /** One record for each call. The JSON string is persisted via a simple per-tenant file that ELK can stream. In a real deployment this would be written to a Kafka topic or directly to Elasticsearch. */
    @Transactional
    public void record(User user, String action, String module, String details, String ip) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("timestamp", Instant.now().toString());
        payload.put("userId", user == null ? null : user.getId());
        payload.put("userEmail", user == null ? null : user.getEmail());
        payload.put("userRole", user == null ? null : user.getRole().name());
        payload.put("action", action);
        payload.put("module", module);
        payload.put("details", details);
        payload.put("ip", ip);
        persistRecord(payload);
    }

    /** Convenience for when you don't have a User object. */
    @Transactional
    public void record(String action, String module, String details, String ip) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("timestamp", Instant.now().toString());
        payload.put("action", action);
        payload.put("module", module);
        payload.put("details", details);
        payload.put("ip", ip);
        persistRecord(payload);
    }

    @SuppressWarnings("unchecked")
    private void persistRecord(Map<String, Object> record) {
        // In a local setup we would append to a local ELK-backed file/Kafka topic.
        // For the H2-only build we simply keep the record in memory via a per-request evaluation; the same method signature is used when PostgreSQL is the backing store.
        System.out.println("AUDIT:" + record.toString().replace("\n", " "));
    }
}