package io.agentmesh.orchestrator;

import org.springframework.stereotype.Component;

/** 占位重试 span 出口；真实 OTel 绑定由 starter 接线后替换。 */
@Component
public class NoOpRetrySpanFactory implements WorkflowOrchestrator.RetrySpanFactory {
    @Override public void newSpan(String traceId, String name) { }
}
