module mcp.placeholder {
    requires agentmesh.plugin.runtime;
    provides agentmesh.plugin.runtime.McpPlugin
            with agentmesh.plugins.mcp.placeholder.PlaceholderMcpPlugin;
}