package agentmesh.skill.sandbox;

import agentmesh.plugin.runtime.PluginManifest;
import agentmesh.plugin.runtime.PluginModuleLoader;
import agentmesh.plugin.runtime.PluginOverloadedException;
import agentmesh.plugin.runtime.PluginResourceManager;
import agentmesh.plugin.runtime.PluginTestSupport;

import java.util.List;
import java.util.Map;

/** 配额传递链整链：配额耗尽 → PluginOverloadedException → 连接 / 进程正确回收。 */
public final class QuotaChainTest implements PluginTestSupport.TestCase {

    @Override
    public String name() { return "quota-chain-exhaustion-and-reclamation"; }

    @Override
    public void run() {
        PluginManifest.ResourceClaim claim =
                new PluginManifest.ResourceClaim(500, 67_108_864, 1, 3_000);
        PluginManifest manifest = new PluginManifest(
                "skill.internal.formatter", PluginManifest.LEVEL_L1, PluginManifest.PUBLISHER_INTERNAL,
                claim, List.of(), "1.0.0", "placeholder-payload-digest");

        PluginResourceManager quotas = new PluginResourceManager();
        PluginManifest.ResourceQuota quota = quotas.resolve(manifest);
        PluginTestSupport.eq(1, quota.concurrency(), "resolve() derives concurrency from plugin.json");
        PluginTestSupport.eq(500L, quota.cpuMillis(), "cpu claim propagated");
        PluginTestSupport.eq(67_108_864L, quota.memoryBytes(), "memory claim propagated");
        PluginTestSupport.eq(3_000L, quota.timeoutMillis(), "timeout claim propagated");

        JvmSandboxExecutor l1 = new JvmSandboxExecutor(new PluginModuleLoader(), Map.of());
        SandboxExecutorRegistry registry =
                new SandboxExecutorRegistry(l1, new WasmSandboxExecutor());
        QuotaAwareSandboxExecutor executor =
                new QuotaAwareSandboxExecutor(registry.delegates(), quotas);

        PluginTestSupport.eq(1, quotas.availablePermits(manifest.pluginId()),
                "one permit before execution");

        PluginTestSupport.expectThrows(PluginOverloadedException.class, () -> {
            quotas.executeWithQuota(manifest.pluginId(), () ->
                    executor.execute(manifest, new SandboxExecutor.SandboxInput("req-1", ""), null));
        }, "nested execution exhausts the quota");

        PluginTestSupport.eq(1, quotas.availablePermits(manifest.pluginId()),
                "permit released after overload");
        SandboxExecutor.SandboxResult after = executor.execute(
                manifest, new SandboxExecutor.SandboxInput("req-2", ""), null);
        PluginTestSupport.check(after != null, "chain reusable after reclamation");
        PluginTestSupport.eq(1, quotas.availablePermits(manifest.pluginId()),
                "final permit count stable");
    }
}