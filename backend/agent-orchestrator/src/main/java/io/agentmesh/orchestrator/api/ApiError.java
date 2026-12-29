package io.agentmesh.orchestrator.api;

import java.util.LinkedHashMap;
import java.util.Map;

/** 稳定错误响应体：{@code error} 恒存在，{@code detail} 仅在有可读性信息时输出。 */
public record ApiError(String error, String detail) {

    public static ApiError of(String code, String detail) {
        return new ApiError(code, detail == null ? "" : detail);
    }

    /** 用 Map 输出，避免为了空字段裁剪再引入一套序列化注解。 */
    public Map<String, Object> body() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", error);
        if (detail != null && !detail.isBlank()) body.put("detail", detail);
        return body;
    }
}
