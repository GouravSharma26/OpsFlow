package com.opsflow.reporting.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Repository
public class ReportingRepository {

    private static final String TERMINAL_SQL = "('RESOLVED', 'CLOSED', 'REJECTED', 'CANCELLED')";

    private final JdbcTemplate jdbcTemplate;

    public ReportingRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long countRequesterOpen(UUID requesterId) {
        return queryLong(
                "SELECT COUNT(*) FROM service_requests WHERE requester_id = ? AND status NOT IN " + TERMINAL_SQL,
                requesterId
        );
    }

    public long countRequesterWaiting(UUID requesterId) {
        return queryLong(
                "SELECT COUNT(*) FROM service_requests WHERE requester_id = ? AND status = 'WAITING_FOR_REQUESTER'",
                requesterId
        );
    }

    public long countRequesterResolvedSince(UUID requesterId, Instant since) {
        return queryLong(
                "SELECT COUNT(*) FROM service_requests WHERE requester_id = ? AND resolved_at >= ?",
                requesterId, Timestamp.from(since)
        );
    }

    public long countAgentOpen(UUID assigneeId) {
        return queryLong(
                "SELECT COUNT(*) FROM service_requests WHERE assignee_id = ? AND status NOT IN " + TERMINAL_SQL,
                assigneeId
        );
    }

    public long countAgentOverdue(UUID assigneeId, Instant now) {
        return queryLong(
                "SELECT COUNT(*) FROM service_requests WHERE assignee_id = ? AND sla_due_at IS NOT NULL "
                        + "AND sla_due_at <= ? AND status NOT IN " + TERMINAL_SQL,
                assigneeId, Timestamp.from(now)
        );
    }

    public long countAgentResolvedSince(UUID assigneeId, Instant since) {
        return queryLong(
                "SELECT COUNT(*) FROM service_requests WHERE assignee_id = ? AND resolved_at >= ?",
                assigneeId, Timestamp.from(since)
        );
    }

    public Map<String, Long> countAgentOpenByPriority(UUID assigneeId) {
        return queryBreakdown(
                "SELECT priority, COUNT(*) AS cnt FROM service_requests WHERE assignee_id = ? "
                        + "AND status NOT IN " + TERMINAL_SQL + " GROUP BY priority",
                assigneeId
        );
    }

    public long countDepartmentOpen(UUID departmentId) {
        return queryLong(
                "SELECT COUNT(*) FROM service_requests WHERE department_id = ? AND status NOT IN " + TERMINAL_SQL,
                departmentId
        );
    }

    public long countDepartmentOverdue(UUID departmentId, Instant now) {
        return queryLong(
                "SELECT COUNT(*) FROM service_requests WHERE department_id = ? AND sla_due_at IS NOT NULL "
                        + "AND sla_due_at <= ? AND status NOT IN " + TERMINAL_SQL,
                departmentId, Timestamp.from(now)
        );
    }

    public long countDepartmentPendingApprovals(UUID departmentId) {
        return queryLong(
                """
                SELECT COUNT(*) FROM request_approvals ra
                JOIN service_requests sr ON sr.id = ra.request_id
                WHERE sr.department_id = ? AND sr.status = 'PENDING_APPROVAL' AND ra.status = 'PENDING'
                """,
                departmentId
        );
    }

    public SlaStats querySlaStats(UUID departmentId, Instant since) {
        String sql = """
                SELECT
                    COUNT(*) AS total_resolved,
                    COUNT(*) FILTER (WHERE sla_due_at IS NULL OR resolved_at <= sla_due_at) AS resolved_on_time,
                    AVG(EXTRACT(EPOCH FROM (resolved_at - created_at)) / 60.0) AS avg_minutes
                FROM service_requests
                WHERE resolved_at IS NOT NULL
                  AND resolved_at >= ?
                  AND (?::uuid IS NULL OR department_id = ?::uuid)
                """;
        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> {
                    long total = rs.getLong("total_resolved");
                    long onTime = rs.getLong("resolved_on_time");
                    Double avgMinutes = rs.getObject("avg_minutes") != null
                            ? Math.round(rs.getDouble("avg_minutes") * 10.0) / 10.0
                            : null;
                    return new SlaStats(total, onTime, avgMinutes);
                },
                Timestamp.from(since),
                departmentId,
                departmentId
        );
    }

    public long countTotalCreatedSince(Instant since) {
        return queryLong("SELECT COUNT(*) FROM service_requests WHERE created_at >= ?", Timestamp.from(since));
    }

    public long countAllOpen() {
        return queryLong("SELECT COUNT(*) FROM service_requests WHERE status NOT IN " + TERMINAL_SQL);
    }

    public Map<String, Long> countAllByStatus() {
        return queryBreakdown("SELECT status, COUNT(*) AS cnt FROM service_requests GROUP BY status");
    }

    public Map<String, Long> countAllByPriority() {
        return queryBreakdown("SELECT priority, COUNT(*) AS cnt FROM service_requests GROUP BY priority");
    }

    private long queryLong(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value != null ? value : 0L;
    }

    private Map<String, Long> queryBreakdown(String sql, Object... args) {
        Map<String, Long> result = new LinkedHashMap<>();
        jdbcTemplate.query(sql, rs -> {
            result.put(rs.getString(1), rs.getLong(2));
        }, args);
        return result;
    }

    public record SlaStats(long totalResolved, long resolvedOnTime, Double averageResolutionMinutes) {
    }
}
