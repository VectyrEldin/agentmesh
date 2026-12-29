package io.agentmesh.orchestrator.governance;

import io.agentmesh.orchestrator.statemachine.GraphModel.WorkflowContext;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.CancellationException;

/** 每节点执行前的预算 / 取消断言；异常类型公开可捕获，由 {@code StateGraph} 转成状态码。 */
@Component
public class BudgetGuard {

    private final AgentBudget.MetricsSink metrics;

    BudgetGuard(AgentBudget.MetricsSink metrics) {
        this.metrics = Objects.requireNonNull(metrics, "metrics sink required");
    }

    public void check(WorkflowContext ctx, AgentBudget budget, AgentCancellation cancellation) {
        // 用 JDK 标准的 CancellationException，避免同名嵌套类遮蔽导致的误捕获。
        if (cancellation.isCancelled()) throw new CancellationException("agent cancelled");
        if (budget.totalTimeout().isZero() || budget.totalTimeout().isNegative()) {
            throw new BudgetExceededException("invalid totalTimeout");
        }
        if (ctx.steps() >= budget.maxSteps() || ctx.tokens() >= budget.maxTokens()) {
            metrics.increment("agentmesh.agent.budget.exceeded",
                    "tenant", String.valueOf(ctx.tenantId()));
            throw new BudgetExceededException("step/token budget exceeded");
        }
        // allowedTools 白名单在节点执行前由 Orchestrator 传入当前 tool 名校验；禁止运行时动态扩权
    }
}
