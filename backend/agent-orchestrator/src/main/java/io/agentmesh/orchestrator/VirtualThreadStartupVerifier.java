// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import java.lang.System.Logger;

/**
 * 启动期断言：开关未生效即阻断启动，并输出可被 CI 正则捕获的日志行。
 * ApplicationRunner / ApplicationArguments / Environment / @Component 按原名出现，不写 import。
 */
@Component
public class VirtualThreadStartupVerifier implements ApplicationRunner {

    private static final Logger LOG = System.getLogger("agentmesh.startup");
    private static final String MARKER = "agentmesh.virtual-threads.enabled=true";
    private static final String SWITCH = "spring.threads.virtual.enabled";

    private final Environment environment;

    public VirtualThreadStartupVerifier(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!Boolean.TRUE.equals(environment.getProperty(SWITCH, Boolean.class))) {
            throw new IllegalStateException(SWITCH + " must be true");
        }
        Thread probe = Thread.ofVirtual().unstarted(() -> { });
        if (!probe.isVirtual()) {
            throw new IllegalStateException("virtual threads unavailable at startup");
        }
        LOG.log(System.Logger.Level.INFO, MARKER);
    }

    public static String marker() { return MARKER; }
    public static String switchKey() { return SWITCH; }
}
