package agentmesh.skill.sandbox;

import agentmesh.plugin.runtime.PluginManifest;
import agentmesh.plugin.runtime.SandboxLevelResolver;

import java.util.Map;

/** 三档 delegate 装配；L2 进程沙箱仅登记证据位、本阶段不产出实现（疑问 2 A）。 */
public final class SandboxExecutorRegistry {
    public static final String L2_DELEGATE_ANCHOR = "ProcessSandboxExecutor";
    public static final String L2_MECHANISM_ANCHOR =
            "independent-worker-jvm-low-privilege-cgroup-network-allowlist";
    public static final String L2_ASSERTION_PHASE = "11";

    private final Map<String, SandboxExecutor> delegates;

    public SandboxExecutorRegistry(JvmSandboxExecutor l1, WasmSandboxExecutor l3) {
        this.delegates = Map.of(PluginManifest.LEVEL_L1, l1, PluginManifest.LEVEL_L3, l3);
    }

    public Map<String, SandboxExecutor> delegates() { return delegates; }

    /** L2 证据位断言：本阶段 delegate 表中不应出现 L2 实现。 */
    public boolean hasL2Delegate() { return delegates.containsKey(PluginManifest.LEVEL_L2); }

    /** 提升生效接线：community 自声明档位被忽略，直接取 L3 delegate。 */
    public SandboxExecutor delegateFor(PluginManifest manifest) {
        return delegates.get(SandboxLevelResolver.resolve(manifest));
    }
}