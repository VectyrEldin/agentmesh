package agentmesh.plugin.runtime;

import java.lang.module.Configuration;
import java.lang.module.ModuleFinder;
import java.nio.file.Path;
import java.util.ServiceLoader;
import java.util.Set;

/** JPMS 模块层隔离：L1 包级封装 + Metaspace 回收。 */
public final class PluginModuleLoader {
    public PluginModule load(Path pluginJar, String pluginId) {
        ModuleFinder finder = ModuleFinder.of(pluginJar);
        Configuration config = ModuleLayer.boot().configuration()
                .resolve(finder, ModuleFinder.ofSystem(), Set.of(pluginId));

        ModuleLayer layer = ModuleLayer.boot().defineModules(
                config, name -> new PluginClassLoader(name, pluginJar));

        ServiceLoader<McpPlugin> loader = ServiceLoader.load(layer, McpPlugin.class);
        McpPlugin plugin = loader.findFirst()
                .orElseThrow(() -> new PluginLoadException("No plugin entry found"));

        return new PluginModule(pluginId, layer, plugin);
    }
}

/** 每层独立 ClassLoader。 */
final class PluginClassLoader extends ClassLoader {
    private final Path pluginJar;

    PluginClassLoader(String name, Path pluginJar) {
        super(name, ClassLoader.getSystemClassLoader());
        this.pluginJar = pluginJar;
    }

    Path pluginJar() { return pluginJar; }
}

/** 加载结果：层引用保留到卸载点，供 Metaspace 回收断言。 */
record PluginModule(String pluginId, ModuleLayer layer, McpPlugin plugin) {}

final class PluginLoadException extends RuntimeException {
    PluginLoadException(String message) { super(message); }
}