package io.agentmesh.orchestrator.config;

import io.agentmesh.orchestrator.mcp.ToolLimits;
import io.agentmesh.orchestrator.state.RedisCache;
import io.agentmesh.orchestrator.state.resp.InMemoryRespClient;
import io.agentmesh.orchestrator.state.resp.SocketRespClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;

/**
 * 载体装配（§2.3 Profile 驱动）：业务代码只依赖端口，具体载体（PG 连接、Redis RESP、
 * 离线内存兜底）集中在本配置类切换。RESP 客户端实现已拆到 {@code state.resp} 包。
 */
@Configuration
@EnableConfigurationProperties(AgentMeshProperties.class)
public class RuntimeWiring {

    /** Boot 的自动 DataSource 被显式排除，这里提供唯一原始连接来源（§10.3 三层兜底第一层）。 */
    @Bean("agentmeshRawDataSource")
    public DataSource agentmeshRawDataSource(Environment env) {
        return new UrlDrivenDataSource(env.getProperty("spring.datasource.url", ""),
                env.getProperty("spring.datasource.username", ""),
                env.getProperty("spring.datasource.password", ""));
    }

    /**
     * 全档唯一 SharedStatePort 实现是 {@link RedisCache}；这里只装配它的 RESP 连接。
     * 兼容两种配置键：application.yml 声明的 {@code spring.data.redis.*} 与历史文档里的
     * {@code agentmesh.redis.*}（旧版只读后者，导致 AGENTMESH_REDIS_HOST 永远不生效）。
     */
    @Bean
    public RedisCache.RespClient respClient(Environment env) {
        String host = env.getProperty("agentmesh.redis.host",
                env.getProperty("spring.data.redis.host", ""));
        if (host == null || host.isBlank()) return new InMemoryRespClient();
        int port = env.getProperty("agentmesh.redis.port", Integer.class,
                env.getProperty("spring.data.redis.port", Integer.class, 6379));
        return new SocketRespClient(host, port);
    }

    /** 显式工具回调的限流阈值来自 application.yml 的 spring.ai.tools.limits.*，单一配置源。 */
    @Bean
    public ToolLimits toolLimits(Environment env) {
        return new ToolLimits(
                env.getProperty("spring.ai.tools.limits.max-per-tool", Integer.class, 40),
                env.getProperty("spring.ai.tools.limits.max-per-turn", Integer.class, 150));
    }
}
