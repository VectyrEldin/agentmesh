package agentmesh.plugin.runtime;

/** 插件入口：由 ServiceLoader 在模块层内发现。 */
public interface McpPlugin {
    String id();
    String invoke(String request);
}