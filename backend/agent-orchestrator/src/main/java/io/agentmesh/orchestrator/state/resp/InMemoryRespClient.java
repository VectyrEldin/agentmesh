package io.agentmesh.orchestrator.state.resp;

import io.agentmesh.orchestrator.state.RedisCache;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 与 RedisCache 契约等价的内存实现：仅用于无依赖的本机冒烟。
 *
 * <p>原实现把值、锁、计数器、TTL 放在四张互不同步的 Map 里，{@code compareAndDelete}
 * 甚至忽略 token 直接删除，任何持有者都能解锁别人的锁。这里用单条 entry + 原子 compute
 * 保证「值 / token / 计数 / 过期」的一致视图，锁释放严格比对 token。
 */
public final class InMemoryRespClient implements RedisCache.RespClient {

    private final ConcurrentHashMap<String, Entry> store = new ConcurrentHashMap<>();

    @Override
    public String get(String key) {
        String[] value = new String[1];
        store.compute(key, (k, e) -> {
            if (expired(e)) return null;
            value[0] = e.value;
            return e;
        });
        return value[0];
    }

    @Override
    public boolean set(String key, String value, Duration ttl) {
        store.compute(key, (k, e) -> {
            Entry entry = expired(e) ? new Entry() : e;
            entry.value = value;
            entry.expiresAt = expiry(ttl);
            return entry;
        });
        return true;
    }

    @Override
    public String setIfAbsent(String key, Duration ttl) {
        String[] token = new String[1];
        store.compute(key, (k, e) -> {
            if (!expired(e)) return e;
            Entry entry = new Entry();
            token[0] = UUID.randomUUID().toString();
            entry.value = token[0];
            entry.expiresAt = expiry(ttl);
            return entry;
        });
        return token[0];
    }

    @Override
    public boolean compareAndDelete(String key, String token) {
        boolean[] removed = {false};
        store.compute(key, (k, e) -> {
            if (expired(e) || token == null || !token.equals(e.value)) return e;
            removed[0] = true;
            return null;
        });
        return removed[0];
    }

    @Override
    public long incrementWithExpiry(String key, Duration window) {
        long[] result = new long[1];
        store.compute(key, (k, e) -> {
            Entry entry = expired(e) ? new Entry() : e;
            long before;
            try {
                before = entry.value == null ? 0 : Long.parseLong(entry.value);
            } catch (NumberFormatException notAnInteger) {
                throw new IllegalStateException("RESP error: value is not an integer", notAnInteger);
            }
            long next = before + 1;
            entry.value = Long.toString(next);
            if (expired(e)) entry.expiresAt = expiry(window);
            result[0] = next;
            return entry;
        });
        return result[0];
    }

    private static boolean expired(Entry entry) {
        return entry == null || entry.value == null || entry.expiresAt <= System.currentTimeMillis();
    }

    private static long expiry(Duration ttl) {
        return ttl == null || ttl.isZero() || ttl.isNegative()
                ? Long.MAX_VALUE
                : System.currentTimeMillis() + ttl.toMillis();
    }

    /** 值即 token（锁）/ 整数字符串（计数），与 RESP 侧保持同一套可见语义。 */
    private static final class Entry {
        private String value;
        private long expiresAt = Long.MAX_VALUE;
    }
}
