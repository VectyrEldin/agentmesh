package io.agentmesh.orchestrator.statemachine;

import io.agentmesh.orchestrator.governance.AgentBudget;
import io.agentmesh.orchestrator.governance.AgentCancellation;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static io.agentmesh.orchestrator.statemachine.GraphModel.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** 治理信号转状态回归：旧实现把预算耗尽 / 节点异常抛成 500。 */
class StateGraphFailureTest {

    private static StateGraph newGraph(NodeExecutor executor) throws Exception {
        Class<?> guardClass = Class.forName("io.agentmesh.orchestrator.governance.BudgetGuard");
        Constructor<?> gc = guardClass.getDeclaredConstructor(AgentBudget.MetricsSink.class);
        gc.setAccessible(true);
        Object guard = gc.newInstance((AgentBudget.MetricsSink) (name, tags) -> { });
        return StateGraph.class.getDeclaredConstructor(NodeExecutor.class, guardClass)
                .newInstance(executor, guard);
    }

    private static WorkflowContext ctx() {
        return new WorkflowContext(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                0, 0, Map.of(), List.of());
    }

    @Test
    void nodeFailureBecomesFailedStatus() throws Exception {
        StateGraph graph = newGraph((node, c) -> { throw new IllegalStateException("node boom"); });
        graph.addNode(new Node(new NodeId("a"), NodeType.LLM, Map.of())).startAt(new NodeId("a"));

        GraphExecutionResult result;
        try (AgentCancellation cancellation = new AgentCancellation()) {
            result = graph.execute(ctx(), AgentBudget.defaults(), cancellation);
        }
        assertEquals(Status.FAILED, result.status());
        assertEquals(0, result.stepsUsed());
        assertFalse(result.cancelled());
    }

    @Test
    void unknownNodeBecomesFailedStatus() throws Exception {
        StateGraph graph = newGraph(new PlaceholderNodeExecutor());
        graph.startAt(new NodeId("missing"));

        GraphExecutionResult result;
        try (AgentCancellation cancellation = new AgentCancellation()) {
            result = graph.execute(ctx(), AgentBudget.defaults(), cancellation);
        }
        assertEquals(Status.FAILED, result.status());
    }

    @Test
    void exhaustedBudgetReturnsBudgetExceeded() throws Exception {
        StateGraph graph = newGraph(new PlaceholderNodeExecutor());
        NodeId a = new NodeId("a");
        graph.addNode(new Node(a, NodeType.LLM, Map.of())).addEdge(a, a).startAt(a);

        GraphExecutionResult result;
        try (AgentCancellation cancellation = new AgentCancellation()) {
            result = graph.execute(ctx(),
                    new AgentBudget(4, 8000, Duration.ofMinutes(5), Set.of()), cancellation);
        }
        assertEquals(Status.BUDGET_EXCEEDED, result.status());
        assertEquals(4, result.stepsUsed());
    }

    @Test
    void missingStartNodeIsAnEmptyCompletion() throws Exception {
        GraphExecutionResult result;
        try (AgentCancellation cancellation = new AgentCancellation()) {
            result = newGraph(new PlaceholderNodeExecutor())
                    .execute(ctx(), AgentBudget.defaults(), cancellation);
        }
        assertEquals(Status.COMPLETED, result.status());
        assertEquals(0, result.stepsUsed());
    }
}
