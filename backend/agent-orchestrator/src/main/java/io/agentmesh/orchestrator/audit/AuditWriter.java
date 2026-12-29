package io.agentmesh.orchestrator.audit;

import io.agentmesh.orchestrator.governance.ExecutionLedger;
import io.agentmesh.orchestrator.session.SessionPort;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 全操作审计写 audit_logs 按月分区表；写入前按 event_id 幂等（§6.1 / §5.4 / §7.7）。 */
@Component
public class AuditWriter {

    private static final String INSERT =
            "INSERT INTO audit_logs (tenant_id, user_id, action, resource, detail) "
                    + "VALUES (?, ?, ?, ?, ?::jsonb)";

    private final ExecutionLedger ledger;
    private final SessionPort.Sql sql;

    public AuditWriter(ExecutionLedger ledger, SessionPort.Sql sql) {
        this.ledger = ledger;
        this.sql = sql;
    }

    /**
     * @param eventId 必须是本次执行专属的审计事件 id（不能复用请求幂等键：
     *                {@code WorkflowOrchestrator} 已用它做过预留，复用会被唯一约束直接拒绝，
     *                导致审计永远不落库）
     */
    public boolean record(SessionPort.SessionScope scope, UUID userId, String action,
                          String resource, String eventId, Map<String, Object> detail) {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("event_id required for audit idempotency");
        }
        if (!ledger.tryReserve(new ExecutionLedger.IdempotencyKey(
                scope.tenantId(), scope.workflowId(), scope.sessionId(), eventId))) {
            return false;
        }
        Map<String, Object> payload = new HashMap<>(detail);
        payload.put("event_id", eventId);
        return sql.execute(INSERT, scope.tenantId(), userId, action, resource, payload) == 1;
    }
}
