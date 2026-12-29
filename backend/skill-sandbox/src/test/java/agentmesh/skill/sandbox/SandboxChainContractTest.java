package agentmesh.skill.sandbox;

import agentmesh.plugin.runtime.PluginTestSupport;
import org.junit.jupiter.api.Test;

import java.util.List;

/** 分级沙箱 / 来源提升 / 配额传递链用例显式聚合（§8.5 / §9.6）。 */
class SandboxChainContractTest {

    @Test
    void sandboxChainCasesAllPass() {
        List<String> passed = new PluginTestSupport.TestSuite()
                .add(new CommunityPromotionTest())
                .add(new QuotaChainTest())
                .runAll();
        PluginTestSupport.eq(2, passed.size(), "two sandbox-chain contract cases");
        PluginTestSupport.check(passed.contains("community-publisher-forced-L3"),
                "community promotion case ran");
        PluginTestSupport.check(passed.contains("quota-chain-exhaustion-and-reclamation"),
                "quota chain case ran");
    }
}
