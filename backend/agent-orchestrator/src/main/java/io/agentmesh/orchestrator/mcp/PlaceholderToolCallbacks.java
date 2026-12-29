package io.agentmesh.orchestrator.mcp;

import io.agentmesh.orchestrator.session.SessionPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** 显式工具回调 Bean：按原名出现，不写第三方 import；精确类型由官方契约执行令补齐（§16.5）。 */
@Component
public class PlaceholderToolCallbacks {

    private final McpTransportPort transport;

    PlaceholderToolCallbacks(McpTransportPort transport) { this.transport = transport; }

    public ToolCallback placeholderEchoTool() {
        return new ToolCallback(
                StreamableHttpMcpAdapter.PLACEHOLDER_TOOL,
                "Single placeholder tool; zero external call");
    }

    public List<ToolCallback> all() { return List.of(placeholderEchoTool()); }

    /** 回调与传输端口真正接线：原先注入的 transport 字段从未被使用。 */
    public McpTransportPort.ToolResponse echo(SessionPort.SessionScope scope,
                                               Map<String, Object> arguments) {
        return transport.invoke(new McpTransportPort.ToolRequest(
                scope, StreamableHttpMcpAdapter.PLACEHOLDER_TOOL, arguments));
    }

    /** 项目自定回调载体；与官方 ToolCallback 的绑定由后续契约执行令完成 */
    record ToolCallback(String name, String description) {}
}
