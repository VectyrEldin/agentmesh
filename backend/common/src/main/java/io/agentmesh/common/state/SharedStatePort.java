// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.common.state;

import java.time.Duration;
import java.util.Optional;

/** 全档唯一共享状态契约：会话共享 / 分布式锁 / 跨实例限流（§2.1 / §5.1）。 */
public interface SharedStatePort {
    Optional<String> read(String key);
    boolean write(String key, String value, Duration ttl);
    LockHandle acquireLock(String key, Duration ttl);
    void releaseLock(LockHandle handle);
    boolean tryRateLimit(String key, long limit, Duration window);

    record LockHandle(String key, String token) {}
    record CacheScope(String tenantId, String model, String promptHash) {}
}