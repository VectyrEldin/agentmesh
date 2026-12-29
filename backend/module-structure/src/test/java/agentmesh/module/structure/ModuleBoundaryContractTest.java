package agentmesh.module.structure;

import agentmesh.plugin.runtime.PluginTestSupport;
import org.junit.jupiter.api.Test;

import java.util.List;

/** R9 模块边界 / 依赖红线用例显式聚合（§4.1 / §16.8 spring-official 规则）。 */
class ModuleBoundaryContractTest {

    @Test
    void moduleBoundaryCasesAllPass() {
        List<String> passed = new PluginTestSupport.TestSuite()
                .add(new ApplicationModulesVerifyTest())
                .runAll();
        PluginTestSupport.eq(1, passed.size(), "module boundary case ran");
        PluginTestSupport.check(passed.contains("application-modules-verify-boundary"),
                "R9 boundary case ran");
    }
}
