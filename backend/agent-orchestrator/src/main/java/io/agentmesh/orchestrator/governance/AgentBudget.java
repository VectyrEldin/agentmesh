package io.agentmesh.orchestrator.governance;

import java.time.Duration;
import java.util.Set;

/** 单次执行硬预算；节点配置缺失即拒绝合并（§4.7 行 947–958）。 */
public record AgentBudget(
        int maxSteps,
        int maxTokens,
        Duration totalTimeout,
        Set<String> allowedTools) {

    public static AgentBudget defaults() {
        return new AgentBudget(20, 8000, Duration.ofMinutes(5), Set.of());
    }

    /** §7.4 业务指标出口，由项目自定占位契约承接 */
    public interface MetricsSink {
        void increment(String name, String... tags);
    }
}
