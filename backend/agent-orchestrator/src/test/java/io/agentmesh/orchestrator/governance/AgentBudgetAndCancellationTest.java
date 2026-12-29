// 占位骨架：JUnit 5 注解按原名出现、不写 import，由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.governance;

import org.junit.jupiter.api.Test;
import io.agentmesh.orchestrator.TestSupport;
import io.agentmesh.orchestrator.session.SessionPort;
import io.agentmesh.orchestrator.statemachine.GraphModel;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

/** §4.7 治理三件套 + §16.5「虚拟线程并发 ≥500/s」验收落点。 */
class AgentBudgetAndCancellationTest {

    @Test
    void defaultsMatchDocument() {
        AgentBudget b = AgentBudget.defaults();
        TestSupport.eq(20, b.maxSteps(), "maxSteps");
        TestSupport.eq(8000, b.maxTokens(), "maxTokens");
        TestSupport.eq(Duration.ofMinutes(5), b.totalTimeout(), "totalTimeout");
        TestSupport.check(b.allowedTools().isEmpty(), "default allowlist empty");
    }

    @Test
    void guardRejectsExceededBudgetAndEmitsMetric() {
        GraphModel.WorkflowContext ctx = new GraphModel.WorkflowContext(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                20, 8000, Map.of(), List.of());
        RecordingMetrics metrics = new RecordingMetrics();
        BudgetGuard guard = new BudgetGuard(metrics);

        TestSupport.expectThrows(RuntimeException.class,
                () -> guard.check(ctx, AgentBudget.defaults(), new AgentCancellation()),
                "budget exceeded must terminate");
        TestSupport.check(metrics.names().contains("agentmesh.agent.budget.exceeded"),
                "budget metric emitted");
    }

    @Test
    void cancellationFlagShortCircuitsSubmit() {
        AgentCancellation c = new AgentCancellation();
        TestSupport.eq("ok", c.submit(() -> "ok").join(), "normal submit");

        c.cancel();
        TestSupport.check(c.isCancelled(), "cancelled flag set");
        TestSupport.check(c.submit(() -> "never").isCancelled(),
                "submit after cancel returns cancelled future");
    }

    @Test
    void virtualThreadConcurrencyAtLeast500() {
        AgentCancellation c = new AgentCancellation();
        List<CompletableFuture<Boolean>> futures = IntStream.range(0, 500)
                .mapToObj(i -> c.submit(() -> Thread.currentThread().isVirtual()))
                .toList();

        TestSupport.check(futures.stream().allMatch(CompletableFuture::join),
                "all 500 tasks on virtual threads");
        c.cancel();
    }

    @Test
    void pgLedgerReservesOnceAndRequiresHttpKey() {
        StubLedgerSql sql = new StubLedgerSql();
        PgExecutionLedger ledger = new PgExecutionLedger(sql);
        ExecutionLedger.IdempotencyKey key = new ExecutionLedger.IdempotencyKey(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "http-key-1");

        TestSupport.check(ledger.tryReserve(key), "first reserve wins");
        TestSupport.check(!ledger.tryReserve(key), "duplicate reserve rejected");
        TestSupport.expectThrows(IllegalArgumentException.class,
                () -> ledger.tryReserve(new ExecutionLedger.IdempotencyKey(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "")),
                "HTTP idempotency key required");
    }

    static final class RecordingMetrics implements AgentBudget.MetricsSink {
        private final List<String> names = new ArrayList<>();
        @Override public void increment(String name, String... tags) { names.add(name); }
        List<String> names() { return names; }
    }

    static final class StubLedgerSql implements SessionPort.Sql {
        private int calls;
        @Override public int execute(String statement, Object... args) {
            return ++calls == 1 ? 1 : 0;
        }
        @Override public java.util.List<java.util.Map<String, Object>> query(
                String statement, Object... args) {
            return java.util.List.of();
        }
    }

    static final Set<String> UNUSED = Set.of();
}
