// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.state;

import org.springframework.stereotype.Component;
import io.agentmesh.common.state.SharedStatePort;
import java.time.Duration;
import java.util.Optional;

/** 全档唯一共享状态实现：RESP 语义由项目自定连接契约承接（§2.1 / §16.2 行 2145）。 */
@Component
public class RedisCache implements SharedStatePort {

    private final RespClient client;
    public RedisCache(RespClient client) { this.client = client; }

    @Override
    public Optional<String> read(String key) { return Optional.ofNullable(client.get(key)); }

    @Override
    public boolean write(String key, String value, Duration ttl) {
        return client.set(key, value, ttl);
    }

    @Override
    public LockHandle acquireLock(String key, Duration ttl) {
        String token = client.setIfAbsent(key, ttl);
        return token == null ? null : new LockHandle(key, token);
    }

    @Override
    public void releaseLock(LockHandle handle) {
        if (handle != null) client.compareAndDelete(handle.key(), handle.token());
    }

    @Override
    public boolean tryRateLimit(String key, long limit, Duration window) {
        return client.incrementWithExpiry(key, window) <= limit;
    }

    /** 项目自定 RESP 连接契约；绑定 Redis 8 由后续执行令完成（§5.1 / §3.5 overlay） */
    public interface RespClient {
        String get(String key);
        boolean set(String key, String value, Duration ttl);
        String setIfAbsent(String key, Duration ttl);
        boolean compareAndDelete(String key, String token);
        long incrementWithExpiry(String key, Duration window);
    }
}
