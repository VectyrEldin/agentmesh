// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.state;

import org.springframework.stereotype.Component;
import io.agentmesh.common.state.AccelerationCachePort;
import java.time.Duration;
import java.util.Optional;

/** 默认穿透；不承担状态正确性、不建第二套向量库（§4.7 / §5.5）。 */
@Component
public class NoOpAcceleration implements AccelerationCachePort {
    @Override public Optional<String> get(CacheScopeHolder scope) { return Optional.empty(); }
    @Override public void put(CacheScopeHolder scope, String value, Duration ttl) { }
    @Override public void invalidatePrefix(CacheScopeHolder scope) { }
}
