package io.agentmesh.orchestrator.sandbox;

import agentmesh.plugin.runtime.PluginManifest;
import agentmesh.plugin.runtime.PluginModuleLoader;
import agentmesh.plugin.runtime.PluginResourceManager;
import agentmesh.skill.sandbox.JvmSandboxExecutor;
import agentmesh.skill.sandbox.QuotaAwareSandboxExecutor;
import agentmesh.skill.sandbox.SandboxExecutorRegistry;
import agentmesh.skill.sandbox.WasmSandboxExecutor;
import io.agentmesh.common.sandbox.SandboxExecutor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 编排服务侧唯一的 SandboxExecutor 端口实现（§9.1.2 / §9.6 配额传递链）。
 *
 * <p>原骨架在此处另行用 ModuleFinder 拼了一套 L1 加载逻辑，与 plugin-runtime 的
 * JPMS ModuleLayer / SandboxLevelResolver / 配额装饰器形成冲突实现。现统一为一条链：
 * 编排端口 → QuotaAwareSandboxExecutor → SandboxExecutorRegistry → L1 JVM / L3 Wasm delegate，
 * 来源提升（community 强制 L3）与配额三段传递由运行时模块统一裁决。
 */
@Component
public class L1ModuleLayerSandboxExecutor implements SandboxExecutor {

    private final QuotaAwareSandboxExecutor delegate;

    public L1ModuleLayerSandboxExecutor() {
        PluginResourceManager quotas = new PluginResourceManager();
        JvmSandboxExecutor l1 = new JvmSandboxExecutor(new PluginModuleLoader(), Map.of());
        WasmSandboxExecutor l3 = new WasmSandboxExecutor();
        SandboxExecutorRegistry registry = new SandboxExecutorRegistry(l1, l3);
        this.delegate = new QuotaAwareSandboxExecutor(registry.delegates(), quotas);
    }

    @Override
    public SandboxResult execute(PluginPackage pkg, SandboxInput input, ResourceQuota quota) {
        PluginManifest manifest = toManifest(pkg);
        agentmesh.skill.sandbox.SandboxExecutor.SandboxResult result = delegate.execute(
                manifest,
                new agentmesh.skill.sandbox.SandboxExecutor.SandboxInput(
                        input.entry(), input.jsonArgs()),
                quotas().resolve(manifest));
        return new SandboxResult(result.succeed(), result.output(), result.reason());
    }

    public PluginResourceManager quotas() {
        return delegate.quotas();
    }

    /** 端口载体 → plugin.json 契约：来源与档位按原名映射，不做隐式提权。 */
    static PluginManifest toManifest(PluginPackage pkg) {
        String level = switch (pkg.declaredLevel()) {
            case L1 -> PluginManifest.LEVEL_L1;
            case L2 -> PluginManifest.LEVEL_L2;
            case L3 -> PluginManifest.LEVEL_L3;
        };
        String publisher = switch (pkg.publisher()) {
            case INTERNAL -> PluginManifest.PUBLISHER_INTERNAL;
            case VERIFIED -> PluginManifest.PUBLISHER_VERIFIED;
            case COMMUNITY -> PluginManifest.PUBLISHER_COMMUNITY;
        };
        ResourceQuota claim = new ResourceQuota(250, 33_554_432, 1, 2_000);
        return new PluginManifest(
                pkg.pluginId(), level, publisher,
                new PluginManifest.ResourceClaim(
                        claim.cpuMillis(), claim.memoryBytes(), claim.concurrency(), claim.timeoutMillis()),
                PluginManifest.LEVEL_L3.equals(level)
                        ? List.of(WasmSandboxExecutor.WASI_CAPABILITY_ANCHOR) : List.of(),
                "1.0.0", "orchestrator-port");
    }
}
