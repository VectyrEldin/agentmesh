// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.runtime;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import io.agentmesh.common.runtime.AgentRuntime;
import static io.agentmesh.common.runtime.AgentRuntime.*;
import java.util.List;

/** 唯一实现，默认注入；模型调用点由项目自定占位网关承接，零真实调用（§2.1 R6）。 */
@Component
@Primary
public class SpringAiRuntime implements AgentRuntime {

    private final ModelGateway gateway;

    public SpringAiRuntime(ModelGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public CompletionResult complete(Prompt prompt, List<Tool> tools) {
        return gateway.invoke(prompt, tools);
    }

    @Override
    public Flux<TokenEvent> stream(Prompt prompt, List<Tool> tools) {
        return gateway.stream(prompt, tools);
    }

    /** 占位契约：真实模型接入由 application-*.yml 的双 profile 与后续执行令承接（§2.1 实现路由） */
    public interface ModelGateway {
        CompletionResult invoke(Prompt prompt, List<Tool> tools);
        Flux<TokenEvent> stream(Prompt prompt, List<Tool> tools);
    }
}

@Component
class PlaceholderModelGateway implements SpringAiRuntime.ModelGateway {
    @Override
    public CompletionResult invoke(Prompt prompt, List<Tool> tools) {
        return new CompletionResult("[placeholder:no-model-call]", 0, 0);
    }
    @Override
    public Flux<TokenEvent> stream(Prompt prompt, List<Tool> tools) {
        return Flux.empty();
    }
}
