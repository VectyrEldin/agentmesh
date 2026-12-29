package agentmesh.plugins.mcp.placeholder;

import agentmesh.plugin.runtime.McpPlugin;

/** 单一占位工具：不引入真实外部系统。 */
public final class PlaceholderMcpPlugin implements McpPlugin {
    public static final String TOOL_ID = "placeholder.echo";

    @Override
    public String id() { return TOOL_ID; }

    @Override
    public String invoke(String request) {
        return TOOL_ID + ":" + (request == null ? "" : request);
    }
}