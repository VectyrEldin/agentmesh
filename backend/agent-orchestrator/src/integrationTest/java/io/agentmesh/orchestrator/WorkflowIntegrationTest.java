package io.agentmesh.orchestrator;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 集成测试（开发流程 §7.3）：真实启动 Spring 上下文与内嵌 Web 容器，
 * 验证「创建工作流 → 触发执行 → 状态流转 / 审计留痕」链路，并覆盖租户隔离与错误分类。
 * 用 JDK HttpClient 而非已移除的 TestRestTemplate；离线内存兜底即可跑通。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WorkflowIntegrationTest {

    private static final String TENANT = "11111111-1111-1111-1111-111111111111";
    private static final String OTHER_TENANT = "22222222-2222-2222-2222-222222222222";
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Test
    void actuatorHealthIsUp() throws Exception {
        HttpResponse<String> response = get("/actuator/health", TENANT);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("UP"), "health must be UP");
    }

    @Test
    void invalidDefinitionReturnsNodeNotFound() throws Exception {
        String body = """
                {"nodes": [], "edges": [{"from": "n1", "to": "n2"}]}
                """;
        HttpResponse<String> response = post("/api/workflows", body, randomKey(), TENANT);
        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("NODE_NOT_FOUND"), "error code NODE_NOT_FOUND");
    }

    @Test
    void workflowExecutionIsAuditedAndIdempotent() throws Exception {
        String body = """
                {"id": "wf-integration", "nodes": [{"id": "a", "type": "LLM"}], "edges": []}
                """;
        String key = randomKey();
        assertEquals(201, post("/api/workflows", body, key, TENANT).statusCode());

        HttpResponse<String> executed = post(
                "/api/workflows/wf-integration/execute", "{\"amount\":42}", key, TENANT);
        assertEquals(200, executed.statusCode());
        assertTrue(executed.body().contains("traceId"), "trace propagated");

        HttpResponse<String> audit = get("/api/executions", TENANT);
        assertEquals(200, audit.statusCode());
        assertTrue(executionCount(audit.body()) >= 1, "execution recorded in audit view");
        assertTrue(audit.body().contains(key), "idempotency key retained in audit view");
    }

    @Test
    void duplicateIdempotencyKeyIsRejectedAsDuplicate() throws Exception {
        String body = """
                {"id": "wf-dup", "nodes": [{"id": "a", "type": "LLM"}], "edges": []}
                """;
        String key = randomKey();
        post("/api/workflows", body, key, TENANT);
        HttpResponse<String> first = post("/api/workflows/wf-dup/execute", "{}", key, TENANT);
        assertEquals(200, first.statusCode());
        HttpResponse<String> second = post("/api/workflows/wf-dup/execute", "{}", key, TENANT);
        assertEquals(200, second.statusCode());
        assertTrue(second.body().contains("DUPLICATE"), "idempotency via unique constraint");
    }

    @Test
    void definitionsAndExecutionsAreTenantScoped() throws Exception {
        String id = "wf-tenant-" + UUID.randomUUID();
        String key = randomKey();
        String body = """
                {"id": "%s", "nodes": [{"id": "a"}], "edges": []}
                """.formatted(id);
        assertEquals(201, post("/api/workflows", body, key, TENANT).statusCode());
        assertEquals(200, post("/api/workflows/" + id + "/execute", "{}", key, TENANT).statusCode());

        HttpResponse<String> otherList = get("/api/workflows", OTHER_TENANT);
        assertFalse(otherList.body().contains(id), "other tenant must not see the definition");
        assertTrue(otherList.body().contains("\"count\":0"), "other tenant list is empty");

        HttpResponse<String> crossExecute =
                post("/api/workflows/" + id + "/execute", "{}", key, OTHER_TENANT);
        assertEquals(404, crossExecute.statusCode());
        assertTrue(crossExecute.body().contains("WORKFLOW_NOT_FOUND"));

        HttpResponse<String> otherExecutions = get("/api/executions", OTHER_TENANT);
        assertTrue(otherExecutions.body().contains("\"count\":0"),
                "other tenant must not see execution keys");
    }

    @Test
    void tenantHeaderErrorsHaveStableCodes() throws Exception {
        HttpResponse<String> missing = get("/api/workflows", null);
        assertEquals(400, missing.statusCode());
        assertTrue(missing.body().contains("TENANT_CLAIM_MISSING"));

        HttpResponse<String> malformed = get("/api/workflows", "not-a-uuid");
        assertEquals(400, malformed.statusCode());
        assertTrue(malformed.body().contains("INVALID_TENANT_ID"));
    }

    @Test
    void conditionalEdgeDrivesTheGraph() throws Exception {
        String id = "wf-conditional-" + UUID.randomUUID();
        String body = """
                {"id": "%s",
                 "nodes": [{"id": "a"}, {"id": "b"}],
                 "edges": [{"from": "a", "to": "b", "condition": "amount >= 10"}],
                 "startNode": "a"}
                """.formatted(id);
        assertEquals(201, post("/api/workflows", body, randomKey(), TENANT).statusCode());
        HttpResponse<String> executed = post(
                "/api/workflows/" + id + "/execute", "{\"amount\":42}", randomKey(), TENANT);
        assertEquals(200, executed.statusCode());
        assertTrue(executed.body().contains("\"last.node\":\"b\""),
                "condition routed execution to node b");
    }

    @Test
    void nullPayloadValuesDoNotBreakExecution() throws Exception {
        String id = "wf-null-" + UUID.randomUUID();
        String body = """
                {"id": "%s", "nodes": [{"id": "a"}], "edges": []}
                """.formatted(id);
        assertEquals(201, post("/api/workflows", body, randomKey(), TENANT).statusCode());
        HttpResponse<String> executed = post(
                "/api/workflows/" + id + "/execute", "{\"meta\":null}", randomKey(), TENANT);
        assertEquals(200, executed.statusCode());
        assertTrue(executed.body().contains("COMPLETED"));
    }

    @Test
    void unknownWorkflowReturnsNotFound() throws Exception {
        HttpResponse<String> response = post(
                "/api/workflows/does-not-exist/execute", "{}", randomKey(), TENANT);
        assertEquals(404, response.statusCode());
        assertTrue(response.body().contains("WORKFLOW_NOT_FOUND"));
    }

    private static int executionCount(String body) {
        Matcher matcher = Pattern.compile("\"count\":(\\d+)").matcher(body);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    private HttpResponse<String> get(String path, String tenant) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .GET();
        if (tenant != null) builder.header("X-Tenant-Id", tenant);
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> post(String path, String body, String key, String tenant)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", key)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        if (tenant != null) builder.header("X-Tenant-Id", tenant);
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static String randomKey() { return "http-" + UUID.randomUUID(); }

    /** 保留契约类型引用，避免导入面被裁剪（§7.3 工作台断言）。 */
    static Map<String, Object> contractPlaceholder() { return Map.of(); }
}
