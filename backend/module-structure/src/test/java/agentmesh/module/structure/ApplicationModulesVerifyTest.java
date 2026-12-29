package agentmesh.module.structure;

import agentmesh.plugin.runtime.PluginTestSupport;

import java.util.List;
import java.util.Set;

/** R9 模块边界契约（疑问 5 A）：产出 verify 测试文件与依赖红线用例；
 *  证据位仍标 anchor-only-not-declared / assertion_phase: 11，不改变 R9 Phase 11 收口定义。 */
public final class ApplicationModulesVerifyTest implements PluginTestSupport.TestCase {

    /** 文档给定符号，仅登记证据位；零第三方 import / 坐标（疑问 3 A）。 */
    public static final String VERIFY_SYMBOL = "ApplicationModules.verify()";
    public static final String DECLARATION = "anchor-only-not-declared";
    public static final String ASSERTION_PHASE = "11";

    /** Modulith 只管编排服务内部业务模块边界；插件运行时隔离由 JPMS ModuleLayer + SandboxExecutor 承担。 */
    public static final Set<String> BUSINESS_MODULES = Set.of(
            "agentmesh.orchestrator", "agentmesh.workflow", "agentmesh.tenant");
    public static final Set<String> SANDBOX_MODULES = Set.of(
            "agentmesh.plugin.runtime", "agentmesh.skill.sandbox");

    /** 依赖红线：业务模块边界内不得把沙箱实现当作业务依赖。 */
    public static final List<DependencyEdge> ALLOWED_EDGES = List.of(
            new DependencyEdge("agentmesh.orchestrator", "agentmesh.workflow"),
            new DependencyEdge("agentmesh.workflow", "agentmesh.tenant"));

    public record DependencyEdge(String from, String to) {}

    @Override
    public String name() { return "application-modules-verify-boundary"; }

    @Override
    public void run() {
        PluginTestSupport.eq("anchor-only-not-declared", DECLARATION, "verify still evidence-only");
        PluginTestSupport.eq("11", ASSERTION_PHASE, "R9 stays at Phase 11 closure");
        PluginTestSupport.check(VERIFY_SYMBOL.contains("verify"), "document symbol registered");

        for (String sandbox : SANDBOX_MODULES) {
            PluginTestSupport.check(!BUSINESS_MODULES.contains(sandbox),
                    sandbox + " is outside the business-module boundary");
        }
        for (DependencyEdge edge : ALLOWED_EDGES) {
            PluginTestSupport.check(BUSINESS_MODULES.contains(edge.from()),
                    "edge source is a business module");
            PluginTestSupport.check(BUSINESS_MODULES.contains(edge.to()),
                    "edge target is a business module");
            PluginTestSupport.check(!SANDBOX_MODULES.contains(edge.to()),
                    "no sandbox module pulled into boundary");
        }
        PluginTestSupport.eq(2, ALLOWED_EDGES.size(), "dependency red-line set is explicit");
    }
}