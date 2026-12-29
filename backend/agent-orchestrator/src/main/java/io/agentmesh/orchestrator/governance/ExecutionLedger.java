package io.agentmesh.orchestrator.governance;

import io.agentmesh.orchestrator.session.SessionPort;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/** PG 唯一约束幂等；event_id 承接 Idempotency-Key（§4.7 / §7.7 / uq_session_events_scope）。 */
public interface ExecutionLedger {
    boolean tryReserve(IdempotencyKey key);

    record IdempotencyKey(UUID tenantId, UUID workflowId, UUID sessionId, String httpKey) {}
}

@Component
class PgExecutionLedger implements ExecutionLedger {

    private static final String RESERVE =
            "INSERT INTO session_events "
                    + "(tenant_id, workflow_id, session_id, event_id, event_type, payload) "
                    + "VALUES (?, ?, ?, ?, 'execution.reserve', ?::jsonb) "
                    + "ON CONFLICT (tenant_id, workflow_id, session_id, event_id) DO NOTHING";

    private final SessionPort.Sql sql;

    PgExecutionLedger(SessionPort.Sql sql) { this.sql = sql; }

    @Override
    public boolean tryReserve(IdempotencyKey key) {
        if (key.httpKey() == null || key.httpKey().isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key required");
        }
        return sql.execute(RESERVE,
                key.tenantId(), key.workflowId(), key.sessionId(), key.httpKey(),
                Map.of("idempotencyKey", key.httpKey())) == 1;
    }
}
