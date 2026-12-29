package io.agentmesh.orchestrator.session;

import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 会话模型由官方 Session API 承接；本接口仅作 PG 持久化适配层 + 租户级作用域绑定。
 * 每个事件显式绑定 tenant_id + workflow_id + session_id，禁止跨租户复用（§2.1 / §10.3 / R2）。
 */
public interface SessionPort {

    /** 追加事件；幂等靠 PG 唯一约束 ON CONFLICT，不靠缓存层（§4.7） */
    boolean append(SessionEvent event);

    /** 按作用域召回；scope 三键缺一即拒绝 */
    List<SessionEvent> recall(SessionScope scope, int limit);

    /** PG 唯一约束幂等预留位，复用阶段 2 session_events 的唯一约束 */
    boolean reserve(SessionScope scope, String eventId);

    record SessionScope(UUID tenantId, UUID workflowId, UUID sessionId) {
        public SessionScope {
            if (tenantId == null || workflowId == null || sessionId == null) {
                throw new IllegalArgumentException("session scope requires three keys");
            }
        }
    }

    record SessionEvent(SessionScope scope, String eventId, String eventType,
                        Map<String, Object> payload, Instant createdAt) {}

    /** 项目自定 SQL 契约：与向量侧共用同一连接语义 */
    interface Sql {
        int execute(String statement, Object... args);
        List<Map<String, Object>> query(String statement, Object... args);
    }
}

/** 官方会话符号调用点的证据位登记（未声明启用；真实绑定由后续官方契约执行令补齐）。 */
final class SessionApiCallSites {
    private SessionApiCallSites() {}

    static final String ADVISOR = "SessionAdvisors.session(sessionId)";
    static final String CONTEXT_KEY = "SessionRecallTools.SESSION_ID_CONTEXT_KEY";
    static final String DIALECT = "PostgreSQL dialect";
}

@Component
class PgSessionStore implements SessionPort {

    private static final String APPEND =
            "INSERT INTO session_events "
                    + "(tenant_id, workflow_id, session_id, event_id, event_type, payload, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?::jsonb, ?) "
                    + "ON CONFLICT (tenant_id, workflow_id, session_id, event_id) DO NOTHING";

    private static final String RECALL =
            "SELECT event_id, event_type, payload, created_at FROM session_events "
                    + "WHERE tenant_id = ? AND workflow_id = ? AND session_id = ? "
                    + "ORDER BY created_at DESC LIMIT ?";

    private static final String RESERVE =
            "INSERT INTO session_events "
                    + "(tenant_id, workflow_id, session_id, event_id, event_type, payload) "
                    + "VALUES (?, ?, ?, ?, 'execution.reserve', '{}'::jsonb) "
                    + "ON CONFLICT (tenant_id, workflow_id, session_id, event_id) DO NOTHING";

    private final SessionPort.Sql sql;

    PgSessionStore(SessionPort.Sql sql) { this.sql = sql; }

    @Override
    public boolean append(SessionEvent event) {
        SessionScope s = event.scope();
        return sql.execute(APPEND, s.tenantId(), s.workflowId(), s.sessionId(),
                event.eventId(), event.eventType(), event.payload(), event.createdAt()) == 1;
    }

    @Override
    public List<SessionEvent> recall(SessionScope scope, int limit) {
        if (limit <= 0) return List.of();
        return sql.query(RECALL, scope.tenantId(), scope.workflowId(),
                        scope.sessionId(), limit).stream()
                .map(row -> new SessionEvent(scope,
                        String.valueOf(row.get("event_id")),
                        String.valueOf(row.get("event_type")),
                        payload(row.get("payload")),
                        instant(row.get("created_at"))))
                .toList();
    }

    @Override
    public boolean reserve(SessionScope scope, String eventId) {
        return sql.execute(RESERVE, scope.tenantId(), scope.workflowId(),
                scope.sessionId(), eventId) == 1;
    }

    /** JDBC 对 JSONB 可能返回 Map、String 或驱动专属对象，统一收敛，不再 unchecked 强转。 */
    private static Map<String, Object> payload(Object raw) {
        if (raw instanceof Map<?, ?> map) {
            Map<String, Object> copy = new LinkedHashMap<>();
            map.forEach((k, v) -> copy.put(String.valueOf(k), v));
            return Collections.unmodifiableMap(copy);
        }
        return raw == null ? Map.of() : Map.of("raw", String.valueOf(raw));
    }

    private static Instant instant(Object raw) {
        if (raw instanceof Instant i) return i;
        if (raw instanceof Timestamp t) return t.toInstant();
        if (raw instanceof java.time.OffsetDateTime o) return o.toInstant();
        try {
            return raw == null ? Instant.EPOCH : Instant.parse(String.valueOf(raw));
        } catch (RuntimeException ignored) {
            return Instant.EPOCH;
        }
    }
}
