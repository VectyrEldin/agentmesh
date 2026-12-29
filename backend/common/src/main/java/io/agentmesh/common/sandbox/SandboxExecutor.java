// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.common.sandbox;

/** 分级隔离统一执行接口，业务不感知背后载体（§9.1.2 行 1445–1459）。 */
public interface SandboxExecutor {
    SandboxResult execute(PluginPackage pkg, SandboxInput input, ResourceQuota quota);

    enum SandboxLevel { L1, L2, L3 }
    enum Publisher { INTERNAL, VERIFIED, COMMUNITY }

    record PluginPackage(String pluginId, SandboxLevel declaredLevel,
                         Publisher publisher, byte[] payload) {}
    record SandboxInput(String entry, String jsonArgs) {}
    record SandboxResult(boolean ok, String output, String violation) {}
    record ResourceQuota(int cpuMillis, long memoryBytes, int concurrency, long timeoutMillis) {}
}