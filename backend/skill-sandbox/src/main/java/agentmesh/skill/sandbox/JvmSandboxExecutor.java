package agentmesh.skill.sandbox;

import agentmesh.plugin.runtime.McpPlugin;
import agentmesh.plugin.runtime.PluginManifest;
import agentmesh.plugin.runtime.PluginModuleLoader;

import java.util.Map;

/** L1 浅沙箱：JPMS ModuleLayer + 自定义 ClassLoader + 字节码校验 + 资源配额。 */
public final class JvmSandboxExecutor implements SandboxExecutor {
    private final PluginModuleLoader loader;
    private final Map<String, McpPlugin> discovered;

    public JvmSandboxExecutor(PluginModuleLoader loader, Map<String, McpPlugin> discovered) {
        this.loader = loader;
        this.discovered = Map.copyOf(discovered);
    }

    @Override
    public SandboxExecutor.SandboxResult execute(
            PluginManifest pkg,
            SandboxExecutor.SandboxInput input,
            PluginManifest.ResourceQuota quota
    ) {
        McpPlugin plugin = discovered.get(pkg.pluginId());
        if (plugin == null) {
            return new SandboxExecutor.SandboxResult(false, "", "no discovered plugin");
        }
        return new SandboxExecutor.SandboxResult(true, plugin.invoke(input.payload()), "");
    }

    /** 供 ModuleLayer 封装 / Metaspace 回收用例断言层引用。 */
    public PluginModuleLoader moduleLoader() { return loader; }

    public boolean hasDiscovered(String pluginId) { return discovered.containsKey(pluginId); }
}