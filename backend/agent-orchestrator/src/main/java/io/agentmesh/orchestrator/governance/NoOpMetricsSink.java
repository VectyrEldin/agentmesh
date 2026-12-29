package io.agentmesh.orchestrator.governance;

import org.springframework.stereotype.Component;

/** 指标出口的默认占位实现；真实 registry 由 OTel starter 接线后替换。 */
@Component
class NoOpMetricsSink implements AgentBudget.MetricsSink {
    @Override public void increment(String name, String... tags) { }
}
