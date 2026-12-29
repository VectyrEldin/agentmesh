// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.gateway;

import org.springframework.stereotype.Component;
import io.agentmesh.orchestrator.tenant.TenantContext;
import java.util.UUID;

/** 网关 key-resolver：全档 Redis 限流 key 前缀 tenant:{id}:*（§10.1 / §2.4.1）。 */
@Component
public class TenantKeyResolver {

    public String resolve(UUID tenantId) {
        return "tenant:" + tenantId + ":*";
    }

    public String resolveCurrent() {
        return "tenant:" + TenantContext.current() + ":*";
    }

    public boolean sameScope(String left, String right) {
        return left.equals(right);
    }
}
