package io.agentmesh.orchestrator.governance;

/**
 * 步骤 / token 预算耗尽。公开类型让状态机可以把预算耗尽转成 {@code BUDGET_EXCEEDED} 状态，
 * 而不是让异常穿过整条执行链路变成 500。
 */
public class BudgetExceededException extends RuntimeException {
    public BudgetExceededException(String message) { super(message); }
}
