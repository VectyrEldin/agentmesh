package agentmesh.skill.sandbox;

import agentmesh.plugin.runtime.PluginManifest;
import agentmesh.plugin.runtime.PluginModuleLoader;
import agentmesh.plugin.runtime.PluginResourceManager;
import agentmesh.plugin.runtime.PluginTestSupport;
import agentmesh.plugin.runtime.SandboxLevelResolver;

import java.util.List;
import java.util.Map;

/** community 忽略自声明档位、强制提升 L3（疑问 4 A 提升生效用例 / 来源提升校验）。 */
public final class CommunityPromotionTest implements PluginTestSupport.TestCase {

    private static final PluginManifest.ResourceClaim CLAIM =
            new PluginManifest.ResourceClaim(250, 33_554_432, 1, 2_000);

    @Override
    public String name() { return "community-publisher-forced-L3"; }

    @Override
    public void run() {
        PluginManifest community = new PluginManifest(
                "skill.community.wasm", PluginManifest.LEVEL_L1, PluginManifest.PUBLISHER_COMMUNITY,
                CLAIM, List.of(WasmSandboxExecutor.WASI_CAPABILITY_ANCHOR),
                "1.0.0", "placeholder-payload-digest");

        PluginTestSupport.eq(PluginManifest.LEVEL_L1, community.sandboxLevel(),
                "self-declared L1 retained as fixture");
        PluginTestSupport.eq(PluginManifest.LEVEL_L3, SandboxLevelResolver.resolve(community),
                "forced to L3");
        PluginTestSupport.check(SandboxLevelResolver.isForcedUpgrade(community),
                "upgrade flagged for CI assertion");

        PluginManifest internal = new PluginManifest(
                "skill.internal.formatter", PluginManifest.LEVEL_L1, PluginManifest.PUBLISHER_INTERNAL,
                CLAIM, List.of(), "1.0.0", "placeholder-payload-digest");
        PluginTestSupport.eq(PluginManifest.LEVEL_L1, SandboxLevelResolver.resolve(internal),
                "internal keeps L1");
        PluginTestSupport.check(!SandboxLevelResolver.isForcedUpgrade(internal),
                "no upgrade for internal");

        JvmSandboxExecutor l1 = new JvmSandboxExecutor(new PluginModuleLoader(), Map.of());
        WasmSandboxExecutor l3 = new WasmSandboxExecutor();
        SandboxExecutorRegistry registry = new SandboxExecutorRegistry(l1, l3);

        PluginTestSupport.check(!registry.hasL2Delegate(), "L2 delegate is evidence-only in this stage");
        PluginTestSupport.eq(l3, registry.delegateFor(community), "community resolves to L3 delegate");
        PluginTestSupport.eq(l1, registry.delegateFor(internal), "internal resolves to L1 delegate");

        PluginResourceManager quotas = new PluginResourceManager();
        QuotaAwareSandboxExecutor executor =
                new QuotaAwareSandboxExecutor(registry.delegates(), quotas);
        SandboxExecutor.SandboxResult result = executor.execute(
                community, new SandboxExecutor.SandboxInput("req-1", "payload"), null);
        PluginTestSupport.check(result.succeed(), "promoted community skill executes");
        PluginTestSupport.eq(WasmSandboxExecutor.WASI_CAPABILITY_ANCHOR, result.output(),
                "L3 capability boundary reached");

        PluginManifest undeclared = new PluginManifest(
                "skill.community.wasm", PluginManifest.LEVEL_L1, PluginManifest.PUBLISHER_COMMUNITY,
                CLAIM, List.of(), "1.0.0", "placeholder-payload-digest");
        SandboxExecutor.SandboxResult denied = executor.execute(
                undeclared, new SandboxExecutor.SandboxInput("req-2", "payload"), null);
        PluginTestSupport.check(!denied.succeed(), "undeclared capability is not visible");
    }
}