package io.agentmesh.orchestrator.mcp;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 配置键 spring.ai.tools.limits.* 的代码侧证据位：每工具 40 / 每轮 150（§16.5 行 2181）。
 *
 * <p>原实现把每工具计数器放在单例 bean 的进程级 {@code ConcurrentHashMap} 里，既无轮次隔离
 * 也无键淘汰：服务累计调用 40 次同一工具后所有后续请求永久失败。现在计数器归 {@link Turn}
 * 所有，一次执行创建一个 Turn，计数随轮次回收；{@link #check} 保留给既有调用点，
 * 并把 {@code perTurnUsed == 0} 视为新轮次起点。
 */
public class ToolLimits {

    private final int maxPerTool;
    private final int maxPerTurn;
    private final Turn defaultTurn;

    public ToolLimits() { this(40, 150); }

    public ToolLimits(int maxPerTool, int maxPerTurn) {
        if (maxPerTool <= 0 || maxPerTurn <= 0) {
            throw new IllegalArgumentException("tool limits must be positive");
        }
        this.maxPerTool = maxPerTool;
        this.maxPerTurn = maxPerTurn;
        this.defaultTurn = new Turn();
    }

    public int maxPerTool() { return maxPerTool; }
    public int maxPerTurn() { return maxPerTurn; }

    /** 每次执行开始时创建，计数只在本轮可见。 */
    public Turn newTurn() { return new Turn(); }

    /** 兼容既有调用点：perTurnUsed 归零即开始新轮次。 */
    public void check(String toolName, int perTurnUsed) {
        if (perTurnUsed == 0) resetTurn();
        defaultTurn.check(toolName, perTurnUsed);
    }

    /** 清空兼容入口的计数器；不影响已经发放的 {@link Turn}。 */
    public void resetTurn() { defaultTurn.reset(); }

    public final class Turn {
        private final ConcurrentHashMap<String, AtomicInteger> counters = new ConcurrentHashMap<>();

        public void check(String toolName, int perTurnUsed) {
            Objects.requireNonNull(toolName, "tool name required");
            if (perTurnUsed < 0) throw new IllegalArgumentException("perTurnUsed must not be negative");
            if (perTurnUsed >= maxPerTurn) {
                throw new IllegalStateException("per-turn tool limit exceeded");
            }
            int used = counters.computeIfAbsent(toolName, k -> new AtomicInteger()).incrementAndGet();
            if (used > maxPerTool) {
                throw new IllegalStateException("per-tool limit exceeded: " + toolName);
            }
        }

        public void reset() { counters.clear(); }

        public int used(String toolName) {
            AtomicInteger counter = counters.get(toolName);
            return counter == null ? 0 : counter.get();
        }
    }
}
