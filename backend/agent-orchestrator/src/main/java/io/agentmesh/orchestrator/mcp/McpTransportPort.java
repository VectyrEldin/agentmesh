package io.agentmesh.orchestrator.mcp;

import io.agentmesh.orchestrator.session.SessionPort;

import java.util.Map;

/** 项目自定传输契约：对齐 §17.4 的 Streamable HTTP 形态，精确 SDK 坐标由后续执行令补齐。 */
public interface McpTransportPort {
    ToolResponse invoke(ToolRequest request);

    record ToolRequest(SessionPort.SessionScope scope, String toolName,
                       Map<String, Object> arguments) {}
    record ToolResponse(boolean ok, String output) {}
}
