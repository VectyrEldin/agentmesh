package agentmesh.skill.sandbox;

import agentmesh.plugin.runtime.PluginManifest;

/** 统一执行抽象：业务代码不感知背后是 JVM、进程还是 Wasm。
 *  与阶段 3 文件 6 同名符号的包级合并由后续官方契约执行令收口（D14）。 */
public interface SandboxExecutor {
    SandboxResult execute(PluginManifest pkg, SandboxInput input, PluginManifest.ResourceQuota quota);

    record SandboxInput(String requestId, String payload) {}

    record SandboxResult(boolean succeed, String output, String reason) {}
}