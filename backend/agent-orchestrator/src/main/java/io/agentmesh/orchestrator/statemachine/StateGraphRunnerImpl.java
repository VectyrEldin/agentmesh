package io.agentmesh.orchestrator.statemachine;

import io.agentmesh.orchestrator.WorkflowOrchestrator;
import io.agentmesh.orchestrator.governance.AgentBudget;
import io.agentmesh.orchestrator.governance.AgentCancellation;
import io.agentmesh.orchestrator.governance.BudgetGuard;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** 把工作流定义实例化为自研 {@link StateGraph} 的唯一运行器（§4.3）。 */
@Component
public class StateGraphRunnerImpl implements WorkflowOrchestrator.StateGraphRunner {

    private final GraphModel.NodeExecutor executor;
    private final BudgetGuard budgetGuard;
    private final ContextCompressionInterceptor compression;

    public StateGraphRunnerImpl(GraphModel.NodeExecutor executor, BudgetGuard budgetGuard,
                                ContextCompressionInterceptor compression) {
        this.executor = executor;
        this.budgetGuard = budgetGuard;
        this.compression = compression;
    }

    @Override
    public GraphModel.GraphExecutionResult execute(
            GraphModel.WorkflowContext ctx, AgentBudget budget,
            AgentCancellation cancellation, List<GraphModel.Node> nodes,
            List<GraphModel.ConditionalEdge> edges, GraphModel.NodeId startNode) {

        if (nodes.isEmpty()) {
            return new GraphModel.GraphExecutionResult(
                    GraphModel.Status.COMPLETED, ctx, 0, false);
        }
        StateGraph graph = new StateGraph(executor, budgetGuard).addInterceptor(compression);
        nodes.forEach(graph::addNode);
        edges.forEach(graph::addConditionalEdge);

        // 无显式条件边时按定义顺序串成线性图；画布的条件表达式由 edges 承载。
        if (edges.isEmpty()) {
            for (int i = 0; i + 1 < nodes.size(); i++) {
                graph.addEdge(nodes.get(i).id(), nodes.get(i + 1).id());
            }
        }
        GraphModel.NodeId start = startNode != null ? startNode : nodes.getFirst().id();
        return graph.startAt(start).execute(ctx, budget, cancellation);
    }

    /** 兼容既有调用点：表达式编译已收口到 {@link ConditionExpression}。 */
    public static GraphModel.ConditionalEdge conditionalEdge(
            GraphModel.NodeId from, GraphModel.NodeId to, String expression) {
        return ConditionExpression.edge(from, to, expression);
    }

    /** 兼容既有调用点：即时求值。 */
    static boolean evaluate(String expression, Map<String, Object> payload) {
        return ConditionExpression.evaluate(expression, payload);
    }
}
