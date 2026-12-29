// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.supervisor;

import org.springframework.stereotype.Component;
import io.agentmesh.orchestrator.governance.AgentCancellation;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** 协调者：虚拟线程池 + CompletableFuture 协作式取消，任一失败即取消其余（§12.1 / §4.7）。 */
@Component
public class Supervisor {

    public List<SubTaskResult> dispatch(List<SubTask> tasks, AgentCancellation cancellation) {
        List<CompletableFuture<SubTaskResult>> inFlight = tasks.stream()
                .map(t -> cancellation.submit(() -> new SubTaskResult(t.id(), t.body().get())))
                .toList();

        CompletableFuture<Void> all = CompletableFuture
                .allOf(inFlight.toArray(CompletableFuture[]::new))
                .orTimeout(5, TimeUnit.SECONDS)
                .exceptionally(e -> {
                    inFlight.forEach(f -> f.cancel(true));
                    return null;
                });
        all.join();

        // 子任务只读、join 后父线程汇总；不在事务方法内 fork（§4.7 / §12.1）
        return inFlight.stream()
                .filter(f -> !f.isCancelled() && !f.isCompletedExceptionally())
                .map(CompletableFuture::join)
                .toList();
    }

    public record SubTask(String id, Supplier<String> body) {}
    public record SubTaskResult(String id, String output) {}
}
