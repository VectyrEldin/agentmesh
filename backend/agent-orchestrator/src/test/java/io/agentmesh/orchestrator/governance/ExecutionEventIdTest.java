package io.agentmesh.orchestrator.governance;

import io.agentmesh.orchestrator.WorkflowOrchestrator;
import io.agentmesh.orchestrator.audit.AuditWriter;
import io.agentmesh.orchestrator.config.AgentMeshProperties;
import io.agentmesh.orchestrator.mcp.ToolAllowlist;
import io.agentmesh.orchestrator.mcp.ToolLimits;
import io.agentmesh.orchestrator.security.AbacEvaluator;
import io.agentmesh.orchestrator.session.SessionPort;
import io.agentmesh.orchestrator.statemachine.GraphModel;
import io.agentmesh.orchestrator.tenant.TenantContext;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 核心链路回归：原实现把同一个 httpKey 同时用于幂等预留、会话完成事件和审计幂等，
 * 三处都撞 uq_session_events_scope 唯一约束，导致后两次写入被静默丢弃。
 */
class ExecutionEventIdTest {

    private final RecordingLedger ledger = new RecordingLedger();
    private final RecordingSql sql = new RecordingSql();
    private final RecordingSessions sessions = new RecordingSessions();
    private final RecordingSpans spans = new RecordingSpans();
    private final AuditWriter audit = new AuditWriter(ledger, sql);

    private final WorkflowOrchestrator orchestrator = new WorkflowOrchestrator(
            sessions, ledger, audit, new AbacEvaluator(), new ToolAllowlist(),
            new ToolLimits(), new CompletedRunner(), spans, new AgentMeshProperties());

    @Test
    void reserveCompletionAndAuditUseDistinctEventIds() throws Exception {
        UUID tenant = UUID.randomUUID();
        TenantContext.callAs(tenant, () -> {
            WorkflowOrchestrator.ExecutionEnvelope result = orchestrator.receive(request(tenant, "http-key"));
            assertEquals("COMPLETED", result.status());
            return null;
        });

        assertTrue(ledger.reserved.contains("http-key"), "request reserve");
        assertTrue(ledger.reserved.contains("http-key:audit"), "audit reserve");
        assertEquals(List.of("http-key:completed"), sessions.eventIds,
                "completion event uses its own id");
        assertEquals(1, sql.auditWrites, "audit INSERT actually executed");
        assertTrue(sql.auditDetails.getFirst().contains("http-key:audit"),
                "audit detail carries event id");
        assertEquals(1, spans.names.size(), "independent retry span emitted");
        assertEquals(Set.of("http-key", "http-key:audit"), ledger.reserved,
                "exactly two distinct reserve events");
    }

    @Test
    void duplicateRequestShortCircuitsBeforeAnyDownstreamWrite() throws Exception {
        UUID tenant = UUID.randomUUID();
        TenantContext.callAs(tenant, () -> {
            orchestrator.receive(request(tenant, "same-key"));
            WorkflowOrchestrator.ExecutionEnvelope duplicate =
                    orchestrator.receive(request(tenant, "same-key"));
            assertEquals("DUPLICATE", duplicate.status());
            return null;
        });
        assertEquals(2, ledger.reserved.size(), "no third reserve on duplicate");
        assertEquals(1, sessions.eventIds.size(), "no completion event on duplicate");
        assertEquals(1, sql.auditWrites, "no audit write on duplicate");
    }

    @Test
    void separateRequestsDoNotShareReservations() throws Exception {
        UUID tenant = UUID.randomUUID();
        TenantContext.callAs(tenant, () -> {
            assertEquals("COMPLETED", orchestrator.receive(request(tenant, "key-a")).status());
            assertEquals("COMPLETED", orchestrator.receive(request(tenant, "key-b")).status());
            return null;
        });
        assertEquals(4, ledger.reserved.size(), "two reserves per successful execution");
        assertEquals(2, sql.auditWrites, "one audit write per execution");
    }

    private static WorkflowOrchestrator.RequestEnvelope request(UUID tenant, String key) {
        return new WorkflowOrchestrator.RequestEnvelope(
                tenant, UUID.randomUUID(), UUID.randomUUID(), tenant,
                "trace-1", key, Map.of("amount", 42), List.of(), List.of(), null);
    }

    private static final class CompletedRunner implements WorkflowOrchestrator.StateGraphRunner {
        @Override
        public GraphModel.GraphExecutionResult execute(
                GraphModel.WorkflowContext ctx, AgentBudget budget,
                AgentCancellation cancellation, List<GraphModel.Node> nodes,
                List<GraphModel.ConditionalEdge> edges, GraphModel.NodeId startNode) {
            assertFalse(cancellation.isCancelled(), "runner receives a live cancellation scope");
            return new GraphModel.GraphExecutionResult(
                    GraphModel.Status.COMPLETED, ctx, 1, false);
        }
    }

    private static final class RecordingLedger implements ExecutionLedger {
        private final Set<String> reserved = new HashSet<>();
        @Override
        public boolean tryReserve(IdempotencyKey key) {
            return reserved.add(key.httpKey());
        }
    }

    private static final class RecordingSessions implements SessionPort {
        private final List<String> eventIds = new ArrayList<>();
        @Override public boolean append(SessionEvent event) { return eventIds.add(event.eventId()); }
        @Override public List<SessionEvent> recall(SessionScope scope, int limit) { return List.of(); }
        @Override public boolean reserve(SessionScope scope, String eventId) { return true; }
    }

    private static final class RecordingSql implements SessionPort.Sql {
        private int auditWrites;
        private final List<String> auditDetails = new ArrayList<>();
        @Override
        public int execute(String statement, Object... args) {
            if (statement.contains("INSERT INTO audit_logs")) {
                auditWrites++;
                auditDetails.add(String.valueOf(args[args.length - 1]));
            }
            return 1;
        }
        @Override
        public List<Map<String, Object>> query(String statement, Object... args) { return List.of(); }
    }

    private static final class RecordingSpans implements WorkflowOrchestrator.RetrySpanFactory {
        private final List<String> names = new ArrayList<>();
        @Override public void newSpan(String traceId, String name) { names.add(name); }
    }
}
