// 占位骨架：JUnit 5 注解按原名出现、不写 import，由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.mcp;

import org.junit.jupiter.api.Test;
import io.agentmesh.orchestrator.TestSupport;
import io.agentmesh.orchestrator.governance.AgentBudget;
import io.agentmesh.orchestrator.session.SessionPort;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 显式工具回调 + 白名单禁扩权 + 每工具 40 / 每轮 150 限流（§4.7 / §16.5 / 疑问 1 A）。 */
class McpToolingTest {

    private static SessionPort.SessionScope scope() {
        return new SessionPort.SessionScope(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
    }

    private static AgentBudget budget() {
        return new AgentBudget(20, 8000, Duration.ofMinutes(5),
                Set.of("placeholder.echo"));
    }

    @Test
    void exactlyOneExplicitToolCallback() {
        StreamableHttpMcpAdapter adapter = new StreamableHttpMcpAdapter();
        PlaceholderToolCallbacks callbacks = new PlaceholderToolCallbacks(adapter);

        TestSupport.eq(1, callbacks.all().size(), "single placeholder tool");
        TestSupport.eq("placeholder.echo", callbacks.all().get(0).name(),
                "explicit callback name");
    }

    @Test
    void placeholderToolMakesNoExternalCall() {
        StreamableHttpMcpAdapter adapter = new StreamableHttpMcpAdapter();
        McpTransportPort.ToolResponse ok = adapter.invoke(
                new McpTransportPort.ToolRequest(scope(), "placeholder.echo", Map.of()));
        McpTransportPort.ToolResponse unknown = adapter.invoke(
                new McpTransportPort.ToolRequest(scope(), "other.tool", Map.of()));

        TestSupport.check(ok.ok(), "registered placeholder tool responds locally");
        TestSupport.check(!ok.output().isBlank(), "placeholder output present");
        TestSupport.check(!unknown.ok(), "unregistered tool rejected");
    }

    @Test
    void allowlistForbidsRuntimeExpansion() {
        ToolAllowlist guard = new ToolAllowlist();
        guard.guard("placeholder.echo", budget());

        TestSupport.expectThrows(IllegalArgumentException.class,
                () -> guard.guard("other.tool", budget()),
                "tool outside allowedTools must fail");
    }

    @Test
    void perToolAndPerTurnLimitsHold() {
        ToolLimits limits = new ToolLimits();
        TestSupport.eq(40, limits.maxPerTool(), "per-tool ceiling");
        TestSupport.eq(150, limits.maxPerTurn(), "per-turn ceiling");

        for (int i = 0; i < 40; i++) limits.check("placeholder.echo", i);
        TestSupport.expectThrows(IllegalStateException.class,
                () -> limits.check("placeholder.echo", 40),
                "41st call exceeds per-tool ceiling");

        limits.resetTurn();
        TestSupport.expectThrows(IllegalStateException.class,
                () -> limits.check("placeholder.echo", 150),
                "per-turn ceiling reached");
    }
}
