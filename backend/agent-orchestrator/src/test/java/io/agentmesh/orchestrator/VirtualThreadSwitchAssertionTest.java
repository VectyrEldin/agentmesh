// 占位骨架：JUnit 5 注解按原名出现、不写 import，由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator;

import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** §16.5 虚拟线程开关断言 + 阶段 2 配置 / 内存画像 / 部署档事实源核对。 */
class VirtualThreadSwitchAssertionTest {

    /** 纯 JDK 向上定位仓库根，不硬编码路径分隔符（§2.3）。 */
    private static Path repoRoot() {
        Path p = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (p != null && !Files.exists(p.resolve("deploy/profile.env"))) {
            p = p.getParent();
        }
        if (p == null) throw new AssertionError("repository root not found");
        return p;
    }

    private static String read(String relative) throws Exception {
        return Files.readString(repoRoot().resolve(relative), StandardCharsets.UTF_8);
    }

    @Test
    void applicationYmlEnablesVirtualThreads() throws Exception {
        String yml = read("backend/agent-orchestrator/src/main/resources/application.yml");
        TestSupport.check(yml.contains("spring:"), "spring root present");
        TestSupport.check(yml.contains("virtual:"), "virtual threads block present");
        TestSupport.check(yml.contains("enabled: true"), "switch set to true");
        TestSupport.check(yml.contains("context-propagation: auto"),
                "full-chain TraceId propagation enabled");
    }

    @Test
    void startupVerifierMarkerIsStable() {
        TestSupport.eq("agentmesh.virtual-threads.enabled=true",
                VirtualThreadStartupVerifier.marker(),
                "startup log assertion marker");
        Thread probe = Thread.ofVirtual().unstarted(() -> { });
        TestSupport.check(probe.isVirtual(), "JDK 25 virtual thread API available");
    }

    @Test
    void devLocalMemoryProfileAsserted() throws Exception {
        String init = read("deploy/dev/init-dev.sh");
        TestSupport.check(init.contains("MaxRAMPercentage=40"), "heap ratio");
        TestSupport.check(init.contains("UseZGC"), "generational ZGC");
        TestSupport.check(init.contains("AGENTMESH_DEV_MEM_PROFILE=16g"),
                "16GB profile exported");
    }

    @Test
    void deployProfileFixedOrder() throws Exception {
        String env = read("deploy/profile.env");
        TestSupport.check(env.contains("DEPLOY_PROFILE=Dep-B,Dep-C,Dep-D"),
                "three deployment tiers in fixed order");
    }

    @Test
    void composeKeepsFourContainersAndOptionalProfile() throws Exception {
        String yaml = read("deploy/dev/compose.dev.yml");
        for (String service : List.of("postgres:", "kafka:", "minio:", "redis:")) {
            TestSupport.check(yaml.contains(service), "default service " + service);
        }
        TestSupport.check(yaml.contains("vector-qdrant"), "optional vector profile only");
        TestSupport.check(yaml.contains("mem_limit"), "per-container memory cap");
    }

    @Test
    void partitionsUseSingleFlywayPath() throws Exception {
        String sql = read("backend/agent-orchestrator/src/main/resources/db/migration/R__partitions.sql");
        TestSupport.check(sql.contains("audit_logs"), "audit parent covered");
        TestSupport.check(sql.contains("token_costs"), "cost parent covered");
        TestSupport.check(sql.contains("to_regclass"), "repeatable migration idempotent");
    }
}
