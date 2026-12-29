package io.agentmesh.orchestrator.governance;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * 仅用 JDK 25 final 特性：虚拟线程 + CompletableFuture + 协作式取消（§4.7）。
 *
 * <p>实现 {@link AutoCloseable}：每次执行用完必须关闭底层 executor，避免请求级执行器堆积。
 * 证据位 {@code newVirtualThreadPerTaskExecutor} 保留在本文件（§16.5）。
 */
public final class AgentCancellation implements AutoCloseable {

    private volatile boolean cancelled = false;
    private final ExecutorService virtualPool = Executors.newVirtualThreadPerTaskExecutor();

    public <T> CompletableFuture<T> submit(Supplier<T> task) {
        if (cancelled || virtualPool.isShutdown()) return cancelled();
        return CompletableFuture.supplyAsync(() -> {
            if (cancelled) throw new CancellationException("agent cancelled");
            return task.get();
        }, virtualPool);
    }

    private static <T> CompletableFuture<T> cancelled() {
        CompletableFuture<T> f = new CompletableFuture<>();
        f.cancel(false);
        return f;
    }

    public boolean isCancelled() { return cancelled; }

    /** SSE 断连 / 用户取消：置标志 + 对在途虚拟线程发中断。 */
    public void cancel() {
        cancelled = true;
        virtualPool.shutdownNow();
    }

    /** 正常完成路径：只关闭执行器，不改取消标志。 */
    @Override
    public void close() {
        if (!cancelled) virtualPool.shutdown();
    }
}
