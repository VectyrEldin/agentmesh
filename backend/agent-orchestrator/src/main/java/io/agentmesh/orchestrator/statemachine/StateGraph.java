package io.agentmesh.orchestrator.statemachine;

import io.agentmesh.orchestrator.governance.AgentBudget;
import io.agentmesh.orchestrator.governance.AgentCancellation;
import io.agentmesh.orchestrator.governance.BudgetExceededException;
import io.agentmesh.orchestrator.governance.BudgetGuard;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;

import static io.agentmesh.orchestrator.statemachine.GraphModel.*;

/** 自研有状态工作流图：条件边 + 循环由 maxSteps 兜底；虚拟线程调度（§4.3 / §4.7 / §17.2）。 */
public final class StateGraph {

    private final Map<NodeId, Node> nodes = new LinkedHashMap<>();
    private final Map<NodeId, NodeId> plainEdges = new HashMap<>();
    private final List<ConditionalEdge> conditionalEdges = new ArrayList<>();
    private final List<NodeExecutionInterceptor> interceptors = new ArrayList<>();
    private final NodeExecutor executor;
    private final BudgetGuard budgetGuard;
    private NodeId start;

    public StateGraph(NodeExecutor executor, BudgetGuard budgetGuard) {
        this.executor = Objects.requireNonNull(executor, "node executor required");
        this.budgetGuard = Objects.requireNonNull(budgetGuard, "budget guard required");
    }

    public StateGraph addNode(Node node) { nodes.put(node.id(), node); return this; }
    public StateGraph addEdge(NodeId from, NodeId to) { plainEdges.put(from, to); return this; }
    public StateGraph addConditionalEdge(ConditionalEdge edge) {
        conditionalEdges.add(edge); return this;
    }
    public StateGraph addInterceptor(NodeExecutionInterceptor interceptor) {
        interceptors.add(interceptor); return this;
    }
    public StateGraph startAt(NodeId id) { this.start = id; return this; }

    /**
     * 执行图；所有可预期的治理信号都转成 {@link Status}，不再把预算 / 取消 / 节点失败
     * 抛给调用方变成 HTTP 500。{@code used >= maxSteps} 与 {@code BUDGET_EXCEEDED} 语义保持一致。
     */
    public GraphExecutionResult execute(WorkflowContext initial, AgentBudget budget,
                                        AgentCancellation cancellation) {
        if (start == null) {
            return new GraphExecutionResult(Status.COMPLETED, initial, 0, false);
        }
        WorkflowContext ctx = initial;
        NodeId cursor = start;
        int used = 0;

        while (cursor != null) {
            if (cancellation.isCancelled()) {
                return new GraphExecutionResult(Status.CANCELLED, ctx, used, true);
            }
            try {
                budgetGuard.check(ctx, budget, cancellation);
            } catch (BudgetExceededException e) {
                return new GraphExecutionResult(Status.BUDGET_EXCEEDED, ctx, used, false);
            } catch (CancellationException e) {
                return new GraphExecutionResult(Status.CANCELLED, ctx, used, true);
            }

            Node node = nodes.get(cursor);
            if (node == null) {
                return new GraphExecutionResult(Status.FAILED, ctx, used, false);
            }

            try {
                for (NodeExecutionInterceptor i : interceptors) ctx = i.beforeNode(node, ctx);
                // JDK 25 final：虚拟线程 + CompletableFuture，与 §12.1 Supervisor 同一套并发原语
                WorkflowContext current = ctx;
                CompletableFuture<WorkflowContext> future =
                        cancellation.submit(() -> executor.execute(node, current));
                ctx = future.join();
            } catch (RuntimeException e) {
                return isCancellation(e)
                        ? new GraphExecutionResult(Status.CANCELLED, ctx, used, true)
                        : new GraphExecutionResult(Status.FAILED, ctx, used, false);
            }

            used++;
            if (used >= budget.maxSteps()) {
                return new GraphExecutionResult(Status.BUDGET_EXCEEDED, ctx, used, false);
            }
            cursor = next(cursor, ctx);
        }
        return new GraphExecutionResult(Status.COMPLETED, ctx, used, false);
    }

    private static boolean isCancellation(Throwable e) {
        Throwable cursor = e;
        while (cursor != null) {
            if (cursor instanceof CancellationException) return true;
            cursor = cursor.getCause();
        }
        return false;
    }

    private NodeId next(NodeId from, WorkflowContext ctx) {
        for (ConditionalEdge edge : conditionalEdges) {
            if (edge.from().equals(from) && edge.condition().test(ctx)) return edge.to();
        }
        return plainEdges.get(from);
    }
}

@Component
class PlaceholderNodeExecutor implements NodeExecutor {
    @Override
    public WorkflowContext execute(Node node, WorkflowContext ctx) {
        // 零真实调用、零费用；真实节点执行由 SpringAiRuntime / MCP 适配接线
        Map<String, Object> next = new HashMap<>(ctx.payload());
        next.put("last.node", node.id().value());
        next.put("last.nodeType", node.type().name());
        return ctx.withPayload(next, ctx.steps() + 1, ctx.tokens());
    }
}
