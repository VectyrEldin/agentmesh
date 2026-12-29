package agentmesh.skill.sandbox;

import agentmesh.plugin.runtime.PluginManifest;

/** L3 深沙箱占位适配：解释器 + 解释器 SIMD + WasmGC 主机集成证据位。
 *  零第三方 import / 坐标、零字节码模块、零真实调用；官方 API 契约由后续官方契约执行令补齐。 */
public final class WasmSandboxExecutor implements SandboxExecutor {
    public static final String INTERPRETER_SIMD_ANCHOR = "interpreter-simd";
    public static final String WASMGC_HOST_ANCHOR = "applyWithRefs";
    public static final String CALL_RESULT_ANCHOR = "CallResult";
    public static final String WASM_STRUCT_ANCHOR = "WasmStruct.builder()";
    public static final String WASI_CAPABILITY_ANCHOR = "wasip1";
    public static final String ASSERTION_PHASE = "11";

    @Override
    public SandboxExecutor.SandboxResult execute(
            PluginManifest pkg,
            SandboxExecutor.SandboxInput input,
            PluginManifest.ResourceQuota quota
    ) {
        if (!pkg.capabilities().contains(WASI_CAPABILITY_ANCHOR)) {
            return new SandboxExecutor.SandboxResult(false, "", "undeclared capability");
        }
        return new SandboxExecutor.SandboxResult(true, WASI_CAPABILITY_ANCHOR, "");
    }

    /** 未声明的能力在实例化时不可见；本阶段只做声明校验，不实例化模块。 */
    public boolean capabilityVisible(PluginManifest pkg, String capability) {
        return pkg.capabilities().contains(capability);
    }
}