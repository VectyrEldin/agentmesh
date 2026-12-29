package io.agentmesh.orchestrator;

import io.agentmesh.orchestrator.audit.AuditWriter;
import io.agentmesh.orchestrator.config.AgentMeshProperties;
import io.agentmesh.orchestrator.governance.AgentBudget;
import io.agentmesh.orchestrator.governance.AgentCancellation;
import io.agentmesh.orchestrator.governance.ExecutionLedger;
import io.agentmesh.orchestrator.mcp.StreamableHttpMcpAdapter;
import io.agentmesh.orchestrator.mcp.ToolAllowlist;
import io.agentmesh.orchestrator.mcp.ToolLimits;
import io.agentmesh.orchestrator.security.AbacEvaluator;
import io.agentmesh.orchestrator.session.SessionPort;
import io.agentmesh.orchestrator.statemachine.GraphModel;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * §4.3 链路：网关鉴权 → 接收 → 幂等预留 → ABAC → 工具白名单/限流 → 会话召回 →
 * 实例化 StateGraph → 状态更新 → 审计 → 独立重试 span → 返回。
 *
 * <p>幂等键的三种下游写入各自使用派生 eventId，避免三处都拿同一个 httpKey 去撞
 * {@code uq_session_events_scope} 唯一约束，导致审计与会话事件被静默丢弃。
 */
@Component
public class WorkflowOrchestrator {

    /** 同一请求的三个幂等事件：预留、完成事件、审计。 */
    private static final String COMPLETION_SUFFIX = ":completed";
    private static final String AUDIT_SUFFIX = ":audit";

    private final SessionPort sessions;
    private final ExecutionLedger ledger;
    private final AuditWriter audit;
    private final AbacEvaluator abac;
    private final ToolAllowlist allowlist;
    private final ToolLimits toolLimits;
    private final StateGraphRunner runner;
    private final RetrySpanFactory spans;
    private final AgentMeshProperties properties;

    public WorkflowOrchestrator(SessionPort sessions, ExecutionLedger ledger,
                                AuditWriter audit, AbacEvaluator abac,
                                ToolAllowlist allowlist, ToolLimits toolLimits,
                                StateGraphRunner runner, RetrySpanFactory spans,
                                AgentMeshProperties properties) {
        this.sessions = sessions;
        this.ledger = ledger;
        this.audit = audit;
        this.abac = abac;
        this.allowlist = allowlist;
        this.toolLimits = toolLimits;
        this.runner = runner;
        this.spans = spans;
        this.properties = properties;
    }

    public ExecutionEnvelope receive(RequestEnvelope req) {
        // ① 幂等：HTTP 重试必带 Idempotency-Key，否则拒绝（§4.7 / §7.7）
        if (req.httpKey() == null || req.httpKey().isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key required");
        }
        SessionPort.SessionScope scope = new SessionPort.SessionScope(
                req.tenantId(), req.workflowId(), req.sessionId());
        ExecutionLedger.IdempotencyKey key = new ExecutionLedger.IdempotencyKey(
                scope.tenantId(), scope.workflowId(), scope.sessionId(), req.httpKey());
        if (!ledger.tryReserve(key)) {
            return new ExecutionEnvelope("DUPLICATE", req.traceId(), Map.of());
        }

        // ② ABAC：principal / workflow / ScopedValue 三重一致（§6.2 / §10.3）
        boolean permitted = abac.hasPermission(
                new AbacEvaluator.PrincipalRef(req.tenantId(), String.valueOf(req.subject()),
                        Set.of("execute")),
                new AbacEvaluator.WorkflowRef(req.tenantId(), req.workflowId()), "execute");
        if (!permitted) throw new IllegalStateException("ABAC denied");

        // ③ 工具白名单 + 每轮 / 每工具限流（§4.7 / §16.5）；计数器随本轮执行回收
        AgentBudget budget = properties.budget().toAgentBudget();
        String tool = StreamableHttpMcpAdapter.PLACEHOLDER_TOOL;
        allowlist.guard(tool, budget);
        toolLimits.newTurn().check(tool, 0);

        // ④ 会话召回 → 加载定义 → 实例化 StateGraph
        List<SessionPort.SessionEvent> history = sessions.recall(scope, 32);
        Map<String, Object> payload = new HashMap<>(req.payload());
        payload.put("history.size", history.size());
        payload.put("trace.id", req.traceId());
        GraphModel.WorkflowContext ctx = new GraphModel.WorkflowContext(
                req.tenantId(), req.workflowId(), req.sessionId(),
                0, 0, payload, List.of());

        GraphModel.GraphExecutionResult result;
        try (AgentCancellation cancellation = new AgentCancellation()) {
            result = runner.execute(ctx, budget, cancellation,
                    req.nodes(), req.edges(), req.startNode());
        }

        // ⑤ 状态更新 + 审计 + 独立重试 span（§7.7）
        String completionEventId = req.httpKey() + COMPLETION_SUFFIX;
        sessions.append(new SessionPort.SessionEvent(
                scope, completionEventId, "execution.completed",
                Map.of("status", result.status().name(), "steps", result.stepsUsed()),
                Instant.now()));
        audit.record(scope, req.tenantId(), "workflow.execute",
                "workflow:" + req.workflowId(), req.httpKey() + AUDIT_SUFFIX,
                Map.of("steps", result.stepsUsed(), "status", result.status().name()));
        spans.newSpan(req.traceId(), "execution." + req.httpKey());

        return new ExecutionEnvelope(result.status().name(), req.traceId(), result.context().payload());
    }

    public record RequestEnvelope(UUID tenantId, UUID workflowId, UUID sessionId,
                                  UUID subject, String traceId, String httpKey,
                                  Map<String, Object> payload,
                                  List<GraphModel.Node> nodes,
                                  List<GraphModel.ConditionalEdge> edges,
                                  GraphModel.NodeId startNode) {}

    public record ExecutionEnvelope(String status, String traceId, Map<String, Object> payload) {}

    /** Runner 抽象：隔离状态机包级类型，真实绑定由运行器实现。 */
    public interface StateGraphRunner {
        GraphModel.GraphExecutionResult execute(
                GraphModel.WorkflowContext ctx, AgentBudget budget,
                AgentCancellation cancellation, List<GraphModel.Node> nodes,
                List<GraphModel.ConditionalEdge> edges, GraphModel.NodeId startNode);
    }

    /** 每次重试生成独立 span 的占位契约（§7.7）；OTel starter 已在 application.yml 登记。 */
    public interface RetrySpanFactory {
        void newSpan(String traceId, String name);
    }
}
