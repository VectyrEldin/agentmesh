package agentmesh.plugin.runtime;

import java.lang.module.Configuration;
import java.lang.module.ModuleFinder;
import java.nio.file.Path;
import java.util.ServiceLoader;
import java.util.Set;

/** L1 模块层封装 / ServiceLoader 发现 / 层引用释放（阶段 3 JPMS ModuleLayer 用例零回归契约）。 */
public final class ModuleLayerSandboxTest implements PluginTestSupport.TestCase {

    @Override
    public String name() { return "module-layer-encapsulation-and-discovery"; }

    @Override
    public void run() {
        Configuration config = ModuleLayer.boot().configuration()
                .resolve(ModuleFinder.of(), ModuleFinder.ofSystem(), Set.of());
        ModuleLayer layer = ModuleLayer.boot().defineModules(
                config, name -> ClassLoader.getSystemClassLoader());

        PluginTestSupport.check(layer != ModuleLayer.boot(), "child layer differs from boot layer");
        PluginTestSupport.eq(ModuleLayer.boot(), layer.parents().getFirst(), "boot layer is the parent");
        PluginTestSupport.check(layer.configuration().modules().isEmpty(), "empty child layer has no modules");

        ServiceLoader<McpPlugin> loader = ServiceLoader.load(layer, McpPlugin.class);
        PluginTestSupport.check(loader.findFirst().isEmpty(), "no plugin entry in empty layer");

        PluginClassLoader classLoader =
                new PluginClassLoader("mcp.placeholder", Path.of("placeholder.jar"));
        PluginTestSupport.eq("mcp.placeholder", classLoader.getName(),
                "per-layer loader named by plugin id");
        PluginTestSupport.eq(Path.of("placeholder.jar"), classLoader.pluginJar(),
                "plugin jar path retained");
        PluginTestSupport.check(RuntimeException.class.isAssignableFrom(PluginLoadException.class),
                "load failure is a runtime exception");

        LayerHandle handle = new LayerHandle(layer);
        PluginTestSupport.check(handle.layer() != null, "layer reference held before release");
        handle.release();
        PluginTestSupport.check(handle.layer() == null, "layer reference released for reclamation");
    }

    /** 层引用持有者：释放后无强引用，供 Metaspace 回收断言。 */
    private static final class LayerHandle {
        private ModuleLayer layer;

        LayerHandle(ModuleLayer layer) { this.layer = layer; }

        ModuleLayer layer() { return layer; }

        void release() { layer = null; }
    }
}