package agentmesh.plugin.runtime;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** 资源配额 + resolve()：配额传递链第二段。 */
public final class PluginResourceManager {
    private final Map<String, Semaphore> quotas = new ConcurrentHashMap<>();
    private final Map<String, PluginManifest.ResourceQuota> resolved = new ConcurrentHashMap<>();

    public PluginManifest.ResourceQuota resolve(PluginManifest manifest) {
        return resolved.computeIfAbsent(
                manifest.pluginId(), id -> PluginManifest.ResourceQuota.from(manifest.resources()));
    }

    public <T> T executeWithQuota(String pluginId, Supplier<T> task) {
        Semaphore sem = quotas.computeIfAbsent(pluginId, id -> new Semaphore(getQuota(id)));
        try {
            if (!sem.tryAcquire(1, 5, TimeUnit.SECONDS)) {
                throw new PluginOverloadedException(pluginId);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PluginOverloadedException(pluginId);
        }
        try {
            return task.get();
        } finally {
            sem.release();
        }
    }

    public int availablePermits(String pluginId) {
        Semaphore sem = quotas.get(pluginId);
        return sem == null ? getQuota(pluginId) : sem.availablePermits();
    }

    private int getQuota(String pluginId) {
        PluginManifest.ResourceQuota q = resolved.get(pluginId);
        return q == null ? 1 : q.concurrency();
    }
}
