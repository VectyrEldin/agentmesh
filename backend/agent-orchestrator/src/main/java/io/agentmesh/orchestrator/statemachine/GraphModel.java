package io.agentmesh.orchestrator.statemachine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** 自研状态机模型载体（§4.3 / §17.2）；维持不动、不引入任何预发布编排组件。 */
public final class GraphModel {
    private GraphModel() {}

    public enum NodeType {
        LLM, MCP, SKILL, CONDITION, APPROVAL, HUMAN_INPUT, SUMMARIZE, CHAT
    }

    /** 与 §4.5 画布节点注册表一一映射：llm / mcp-tool / skill / condition / approval / human-input */
    public record Node(NodeId id, NodeType type, Map<String, Object> config) {}
    public record NodeId(String value) {}

    public record ConditionalEdge(NodeId from, Predicate<WorkflowContext> condition, NodeId to) {}

    public record WorkflowContext(
            UUID tenantId, UUID workflowId, UUID sessionId,
            int steps, int tokens, Map<String, Object> payload, List<NodeId> pinnedNodes) {
        public boolean hasPinnedNodes() { return pinnedNodes != null && !pinnedNodes.isEmpty(); }
        public WorkflowContext withPayload(Map<String, Object> next, int steps, int tokens) {
            // JSON 允许 null 值；Map.copyOf 会拒绝，导致含 null 的请求被判为节点失败。
            return new WorkflowContext(tenantId, workflowId, sessionId,
                    steps, tokens,
                    Collections.unmodifiableMap(new LinkedHashMap<>(next)), pinnedNodes);
        }
    }

    public enum Status { COMPLETED, BUDGET_EXCEEDED, CANCELLED, FAILED }
    public record GraphExecutionResult(
            Status status, WorkflowContext context, int stepsUsed, boolean cancelled) {}

    public interface NodeExecutionInterceptor {
        WorkflowContext beforeNode(Node node, WorkflowContext ctx);
    }

    public interface NodeExecutor {
        WorkflowContext execute(Node node, WorkflowContext ctx);
    }

    public enum CompressionPolicy { SUMMARIZE, SLIDING_WINDOW, RETAIN_KEY_NODES }
}
