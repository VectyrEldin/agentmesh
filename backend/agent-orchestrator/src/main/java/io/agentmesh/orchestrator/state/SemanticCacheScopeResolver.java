// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.state;

import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/** 语义缓存按租户 scope 强制隔离，防止跨租户串数据（§2.1 / §4.7 / §10.3）。 */
@Component
public final class SemanticCacheScopeResolver {

    public String resolve(String tenantId, String model, String promptHash) {
        requireTenant(tenantId);
        return "tenant:" + tenantId + ":model:" + model + ":prompt:" + promptHash;
    }

    public String promptHash(String prompt) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest(prompt.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (Exception e) {
            throw new IllegalStateException("digest unavailable", e);
        }
    }

    public void assertSameScope(String left, String right) {
        if (!left.equals(right)) throw new IllegalStateException("cross-tenant cache scope");
    }

    private static void requireTenant(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("tenant scope missing");
        }
    }
}
