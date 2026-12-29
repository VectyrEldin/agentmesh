// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.common.runtime;

import reactor.core.publisher.Flux;
import java.util.List;

/** 统一 AI 编排边界：业务代码只依赖此接口，实现唯一（§2.1 行 232–242）。 */
public interface AgentRuntime {

    CompletionResult complete(Prompt prompt, List<Tool> tools);
    Flux<TokenEvent> stream(Prompt prompt, List<Tool> tools);

    record Prompt(String text, java.util.Map<String, Object> metadata) {}
    record Tool(String name, String description) {}
    record CompletionResult(String text, int inputTokens, int outputTokens) {}
    record TokenEvent(String delta) {}
}
