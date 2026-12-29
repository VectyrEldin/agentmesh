package agentmesh.skill.sandbox;

import agentmesh.plugin.runtime.PluginManifest;
import agentmesh.plugin.runtime.PluginResourceManager;
import agentmesh.plugin.runtime.SandboxLevelResolver;

import java.util.Map;

/** 装饰器：plugin.json → PluginResourceManager → SandboxExecutor 三段串联。 */
public final class QuotaAwareSandboxExecutor implements SandboxExecutor {
    private final Map<String, SandboxExecutor> delegates;
    private final PluginResourceManager quotas;

    public QuotaAwareSandboxExecutor(Map<String, SandboxExecutor> delegates, PluginResourceManager quotas) {
        this.delegates = Map.copyOf(delegates);
        this.quotas = quotas;
    }

    @Override
    public SandboxExecutor.SandboxResult execute(
            PluginManifest pkg,
            SandboxExecutor.SandboxInput input,
            PluginManifest.ResourceQuota ignored
    ) {
        String level = SandboxLevelResolver.resolve(pkg);
        PluginManifest.ResourceQuota quota = quotas.resolve(pkg);
        SandboxExecutor delegate = delegates.get(level);
        if (delegate == null) {
            throw new IllegalStateException("no delegate for level " + level);
        }
        return quotas.executeWithQuota(pkg.pluginId(), () -> delegate.execute(pkg, input, quota));
    }

    public PluginResourceManager quotas() { return quotas; }
}