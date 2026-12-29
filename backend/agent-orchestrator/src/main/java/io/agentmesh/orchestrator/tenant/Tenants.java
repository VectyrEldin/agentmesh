package io.agentmesh.orchestrator.tenant;

import io.agentmesh.orchestrator.api.ApiException;

import java.util.UUID;

/** 入口层唯一的租户头解析：把「缺失」与「非法 UUID」区分为两个稳定错误码。 */
public final class Tenants {
    private Tenants() {}

    public static UUID require(String header) {
        if (header == null || header.isBlank()) {
            throw ApiException.badRequest("TENANT_CLAIM_MISSING", "X-Tenant-Id claim missing");
        }
        try {
            return UUID.fromString(header.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("INVALID_TENANT_ID", "X-Tenant-Id must be a UUID");
        }
    }
}
