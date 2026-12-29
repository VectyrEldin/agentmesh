package io.agentmesh.orchestrator.mcp;

import org.springframework.stereotype.Component;

/** 单一占位工具接入示例：零真实外部调用、零费用、不引入任何外部系统。 */
@Component
public class StreamableHttpMcpAdapter implements McpTransportPort {

    public static final String PLACEHOLDER_TOOL = "placeholder.echo";

    @Override
    public ToolResponse invoke(ToolRequest request) {
        if (request == null || !PLACEHOLDER_TOOL.equals(request.toolName())) {
            return new ToolResponse(false, "tool not registered");
        }
        return new ToolResponse(true, "[placeholder:mcp-no-external-call]");
    }
}
