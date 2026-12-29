// 占位骨架：JUnit 5 注解按原名出现、不写 import，由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.state;

import org.junit.jupiter.api.Test;
import io.agentmesh.common.state.AccelerationCachePort;
import io.agentmesh.common.state.SharedStatePort;
import io.agentmesh.orchestrator.TestSupport;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/** 租户 scope 隔离 + 默认 NoOp 穿透 + 唯一共享状态实现委托语义（§2.1 / §4.7 / §10.1）。 */
class SemanticCacheScopeTest {

    @Test
    void cacheKeysAreTenantScoped() {
        SemanticCacheScopeResolver resolver = new SemanticCacheScopeResolver();
        String a = resolver.resolve("t-1", "model-a", "hash-1");
        String b = resolver.resolve("t-2", "model-a", "hash-1");

        TestSupport.check(a.startsWith("tenant:t-1:"), "tenant prefix enforced");
        TestSupport.check(!a.equals(b), "different tenants never share a key");
        resolver.assertSameScope(a, resolver.resolve("t-1", "model-a", "hash-1"));
        TestSupport.expectThrows(IllegalStateException.class,
                () -> resolver.assertSameScope(a, b), "cross-tenant scope rejected");
    }

    @Test
    void promptHashIsStableSha256() {
        SemanticCacheScopeResolver resolver = new SemanticCacheScopeResolver();
        String h = resolver.promptHash("hello");
        TestSupport.eq(64, h.length(), "hex digest length");
        TestSupport.eq(h, resolver.promptHash("hello"), "stable digest");
    }

    @Test
    void emptyTenantRejected() {
        SemanticCacheScopeResolver resolver = new SemanticCacheScopeResolver();
        TestSupport.expectThrows(IllegalStateException.class,
                () -> resolver.resolve("", "model-a", "hash-1"),
                "blank tenant scope rejected");
    }

    @Test
    void defaultAccelerationAlwaysMisses() {
        NoOpAcceleration cache = new NoOpAcceleration();
        AccelerationCachePort.CacheScopeHolder holder =
                new AccelerationCachePort.CacheScopeHolder("t-1", "model-a", "hash-1");

        TestSupport.check(cache.get(holder).isEmpty(), "default miss");
        cache.put(holder, "value", Duration.ofSeconds(1));
        TestSupport.check(cache.get(holder).isEmpty(), "put does not retain state");
        cache.invalidatePrefix(holder);
    }

    @Test
    void singleSharedStateImplementationDelegates() {
        StubRespClient client = new StubRespClient();
        RedisCache cache = new RedisCache(client);

        TestSupport.check(cache.write("k", "v", Duration.ofSeconds(1)), "write delegated");
        TestSupport.eq("v", cache.read("k").orElse(null), "read delegated");
        SharedStatePort.LockHandle handle =
                cache.acquireLock("lock", Duration.ofSeconds(1));
        TestSupport.check(handle != null, "lock acquired");
        cache.releaseLock(handle);
        TestSupport.check(cache.tryRateLimit("quota", 2, Duration.ofSeconds(1)),
                "first rate-limit unit allowed");
    }

    static final class StubRespClient implements RedisCache.RespClient {
        private final Map<String, String> store = new HashMap<>();
        private final AtomicLong counter = new AtomicLong();
        @Override public String get(String key) { return store.get(key); }
        @Override public boolean set(String key, String value, Duration ttl) {
            store.put(key, value); return true;
        }
        @Override public String setIfAbsent(String key, Duration ttl) {
            return "token-" + counter.incrementAndGet();
        }
        @Override public boolean compareAndDelete(String key, String token) { return true; }
        @Override public long incrementWithExpiry(String key, Duration window) {
            return counter.incrementAndGet();
        }
    }
}
