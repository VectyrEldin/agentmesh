// 占位骨架：JUnit 5 注解按原名出现、不写 import，由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.statemachine;

import org.junit.jupiter.api.Test;
import io.agentmesh.orchestrator.TestSupport;
import io.agentmesh.orchestrator.governance.AgentBudget;
import io.agentmesh.orchestrator.governance.AgentCancellation;
import static io.agentmesh.orchestrator.statemachine.GraphModel.*;
import java.lang.reflect.Constructor;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** 自研状态机骨架验收：条件边、循环上限、虚拟线程调度、协作式取消、8000 token 压缩（§4.3 / §4.4 / §4.7）。 */
class StateGraphTest {

    private static final UUID T = UUID.randomUUID();
    private static final UUID W = UUID.randomUUID();
    private static final UUID S = UUID.randomUUID();

    /** 跨包包级类型用纯 JDK 反射构造，不回改第 1 部分、不写第三方符号（阶段 3 疑问 1 A）。 */
    private static StateGraph newGraph(NodeExecutor executor) throws Exception {
        Class<?> guardClass =
                Class.forName("io.agentmesh.orchestrator.governance.BudgetGuard");
        Constructor<?> gc = guardClass.getDeclaredConstructor(AgentBudget.MetricsSink.class);
        gc.setAccessible(true);
        Object guard = gc.newInstance(new RecordingMetrics());
        Constructor<StateGraph> sc =
                StateGraph.class.getDeclaredConstructor(NodeExecutor.class, guardClass);
        sc.setAccessible(true);
        return sc.newInstance(executor, guard);
    }

    private static WorkflowContext ctx(Map<String, Object> payload) {
        return new WorkflowContext(T, W, S, 0, 0, payload, List.of());
    }

    @Test
    void conditionalEdgeTakesPriorityOverPlainEdge() throws Exception {
        NodeId a = new NodeId("a"), b = new NodeId("b"), c = new NodeId("c");
        StateGraph graph = newGraph(new PlaceholderNodeExecutor());
        graph.addNode(new Node(a, NodeType.LLM, Map.of()))
                .addNode(new Node(b, NodeType.MCP, Map.of()))
                .addNode(new Node(c, NodeType.APPROVAL, Map.of()))
                .addConditionalEdge(new ConditionalEdge(
                        a, x -> "left".equals(x.payload().get("route")), b))
                .addEdge(a, c)
                .startAt(a);

        GraphExecutionResult r = graph.execute(
                ctx(Map.of("route", "left")), AgentBudget.defaults(), new AgentCancellation());

        TestSupport.eq(Status.COMPLETED, r.status(), "conditional graph status");
        TestSupport.eq("b", r.context().payload().get("last.node"), "conditional edge target");
    }

    @Test
    void selfLoopStopsAtMaxSteps() throws Exception {
        NodeId a = new NodeId("a");
        StateGraph graph = newGraph(new PlaceholderNodeExecutor());
        graph.addNode(new Node(a, NodeType.LLM, Map.of()))
                .addEdge(a, a)
                .startAt(a);

        AgentBudget budget = new AgentBudget(3, 8000, Duration.ofMinutes(5), Set.of());
        GraphExecutionResult r = graph.execute(
                ctx(Map.of()), budget, new AgentCancellation());

        TestSupport.eq(Status.BUDGET_EXCEEDED, r.status(), "loop must be bounded");
        TestSupport.eq(3, r.stepsUsed(), "stepsUsed equals maxSteps");
    }

    @Test
    void nodeExecutesOnVirtualThread() throws Exception {
        AtomicBoolean onVirtual = new AtomicBoolean(false);
        NodeExecutor probe = (node, c) -> {
            onVirtual.set(Thread.currentThread().isVirtual());
            return c;
        };
        NodeId a = new NodeId("a");
        StateGraph graph = newGraph(probe);
        graph.addNode(new Node(a, NodeType.LLM, Map.of())).startAt(a);

        graph.execute(ctx(Map.of()), AgentBudget.defaults(), new AgentCancellation());

        TestSupport.check(onVirtual.get(), "node must run on a virtual thread");
    }

    @Test
    void cancellationStopsBeforeAnySubmit() throws Exception {
        NodeId a = new NodeId("a");
        StateGraph graph = newGraph(new PlaceholderNodeExecutor());
        graph.addNode(new Node(a, NodeType.LLM, Map.of())).startAt(a);

        AgentCancellation cancellation = new AgentCancellation();
        cancellation.cancel();
        GraphExecutionResult r = graph.execute(
                ctx(Map.of()), AgentBudget.defaults(), cancellation);

        TestSupport.eq(Status.CANCELLED, r.status(), "cancel must short-circuit");
        TestSupport.eq(true, r.cancelled(), "cancelled flag");
    }

    @Test
    void compressionInterceptorFiresAt8000Tokens() {
        ContextCompressionInterceptor interceptor =
                new ContextCompressionInterceptor(new CompressionPolicyRouter());
        StringBuilder blob = new StringBuilder();
        for (int i = 0; i < 33000; i++) blob.append('x');

        WorkflowContext out = interceptor.beforeNode(
                new Node(new NodeId("chat"), NodeType.CHAT, Map.of()),
                ctx(Map.of("blob", blob.toString())));

        TestSupport.check(out.payload().containsKey("compression.policy"),
                "compression policy evidence");
        TestSupport.eq("SLIDING_WINDOW", out.payload().get("compression.policy"),
                "chat node selects sliding window");
    }

    static final class RecordingMetrics implements AgentBudget.MetricsSink {
        private final List<String> names = new ArrayList<>();
        @Override public void increment(String name, String... tags) { names.add(name); }
        List<String> names() { return names; }
    }
}
