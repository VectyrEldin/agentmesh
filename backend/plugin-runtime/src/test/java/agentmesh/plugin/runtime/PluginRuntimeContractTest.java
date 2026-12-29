package agentmesh.plugin.runtime;

import org.junit.jupiter.api.Test;

import java.util.List;

/** 显式聚合自定义断言载体（D19），由 ./gradlew test 经 JUnit Platform 真实执行。 */
class PluginRuntimeContractTest {

    @Test
    void contractCasesAllPass() {
        List<String> passed = new PluginTestSupport.TestSuite()
                .add(new ModuleLayerSandboxTest())
                .add(new SignatureVerificationTest())
                .runAll();
        PluginTestSupport.eq(2, passed.size(), "two plugin-runtime contract cases");
        PluginTestSupport.check(passed.contains("module-layer-encapsulation-and-discovery"),
                "JPMS zero-regression case ran");
        PluginTestSupport.check(passed.contains("ed25519-placeholder-verification"),
                "signature case ran");
    }
}
