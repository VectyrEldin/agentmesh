package io.agentmesh.orchestrator.config;

import io.agentmesh.orchestrator.governance.AgentBudget;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Set;

/**
 * 类型化运行参数（原先散落在编排器里的魔法数字）。
 *
 * <p>工具限流仍由 {@code spring.ai.tools.limits.*} 单一来源提供，见 {@code RuntimeWiring#toolLimits}，
 * 避免把同一个阈值维护成两份配置。
 */
@ConfigurationProperties("agentmesh")
public class AgentMeshProperties {

    private final Budget budget = new Budget();

    public Budget budget() { return budget; }

    public static final class Budget {
        private int maxSteps = 20;
        private int maxTokens = 8000;
        private Duration totalTimeout = Duration.ofMinutes(5);
        private Set<String> allowedTools = Set.of("placeholder.echo");

        public int getMaxSteps() { return maxSteps; }
        public void setMaxSteps(int maxSteps) { this.maxSteps = maxSteps; }
        public int getMaxTokens() { return maxTokens; }
        public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }
        public Duration getTotalTimeout() { return totalTimeout; }
        public void setTotalTimeout(Duration totalTimeout) { this.totalTimeout = totalTimeout; }
        public Set<String> getAllowedTools() { return allowedTools; }
        public void setAllowedTools(Set<String> allowedTools) { this.allowedTools = allowedTools; }

        public AgentBudget toAgentBudget() {
            if (maxSteps <= 0 || maxTokens <= 0 || totalTimeout == null || totalTimeout.isNegative()
                    || totalTimeout.isZero() || allowedTools == null) {
                throw new IllegalStateException("agentmesh.budget configuration is invalid");
            }
            return new AgentBudget(maxSteps, maxTokens, totalTimeout, Set.copyOf(allowedTools));
        }
    }
}
