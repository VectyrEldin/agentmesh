package io.agentmesh.orchestrator.api;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** 名称型外部 id → 稳定内部 UUID，保持字符串 id 的对外使用方式不变。 */
public final class RequestIds {
    private RequestIds() {}

    public static UUID stableUuid(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException ignored) {
            return UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** 同一 Idempotency-Key 的 HTTP 重试必须映射到同一会话作用域，PG 唯一约束才会拦截重复执行。 */
    public static UUID stableSession(String workflowId, String httpKey) {
        return UUID.nameUUIDFromBytes((workflowId + ":" + httpKey)
                .getBytes(StandardCharsets.UTF_8));
    }
}
