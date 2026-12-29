package agentmesh.plugin.runtime;

/** 配额耗尽即抛出，连接 / 进程由调用方回收；公开给 skill-sandbox 模块用于配额链用例。 */
public final class PluginOverloadedException extends RuntimeException {
    public PluginOverloadedException(String pluginId) {
        super("plugin overloaded: " + pluginId);
    }
}
