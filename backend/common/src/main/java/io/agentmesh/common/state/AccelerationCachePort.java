// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.common.state;

import java.time.Duration;
import java.util.Optional;

/** 可选查询 / 语义加速层：默认穿透、不承担状态正确性（§2.1 / §4.7 / §5.5）。 */
public interface AccelerationCachePort {
    Optional<String> get(CacheScopeHolder scope);
    void put(CacheScopeHolder scope, String value, Duration ttl);
    void invalidatePrefix(CacheScopeHolder scope);

    record CacheScopeHolder(String tenantId, String model, String promptHash) {}
}