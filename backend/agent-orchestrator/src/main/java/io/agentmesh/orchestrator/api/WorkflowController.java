package io.agentmesh.orchestrator.api;

import io.agentmesh.orchestrator.WorkflowOrchestrator;
import io.agentmesh.orchestrator.tenant.TenantContext;
import io.agentmesh.orchestrator.tenant.Tenants;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 编排服务对外 HTTP 边界（§4.3 流程入口）。
 *
 * <p>本类只做协议适配：租户头解析、定义登记、执行触发、视图渲染。定义解析在
 * {@link WorkflowDefinitionParser}，租户隔离存储在 {@link WorkflowRegistry}，
 * 异常语义在 {@link ApiExceptionHandler}；领域逻辑一律下沉到 {@link WorkflowOrchestrator}。
 */
@RestController
@RequestMapping("/api")
public class WorkflowController {

    private final WorkflowOrchestrator orchestrator;
    private final WorkflowRegistry registry;
    private final WorkflowDefinitionParser parser = new WorkflowDefinitionParser();

    public WorkflowController(WorkflowOrchestrator orchestrator, WorkflowRegistry registry) {
        this.orchestrator = orchestrator;
        this.registry = registry;
    }

    /** 简单读接口：只返回当前租户的定义。 */
    @GetMapping("/workflows")
    public Map<String, Object> list(@RequestHeader(value = "X-Tenant-Id", required = false) String tenant) {
        UUID tenantId = Tenants.require(tenant);
        List<Map<String, Object>> items = registry.views(tenantId);
        return Map.of("items", items, "count", items.size());
    }

    /** 创建 / 校验工作流定义；边引用不存在的节点时返回 400 NODE_NOT_FOUND（开发流程 §7.2）。 */
    @PostMapping("/workflows")
    public ResponseEntity<Map<String, Object>> create(
            @RequestHeader(value = "X-Tenant-Id", required = false) String tenant,
            @RequestBody(required = false) Map<String, Object> body) {
        UUID tenantId = Tenants.require(tenant);
        String id = registry.save(tenantId, parser.parse(body, tenantId));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id, "status", "CREATED"));
    }

    /** 触发一次执行：显式绑定租户 ScopedValue、生成 traceId 与 Idempotency-Key。 */
    @PostMapping("/workflows/{id}/execute")
    public ResponseEntity<Map<String, Object>> execute(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-Tenant-Id", required = false) String tenantHeader,
            @RequestHeader(value = "Idempotency-Key", required = false) String httpKey,
            @RequestBody(required = false) Map<String, Object> body) {
        UUID tenant = Tenants.require(tenantHeader);
        WorkflowDefinition definition = registry.find(tenant, id);
        if (definition == null) {
            throw ApiException.notFound("WORKFLOW_NOT_FOUND", "workflow not found: " + id);
        }
        String key = httpKey == null || httpKey.isBlank() ? UUID.randomUUID().toString() : httpKey;
        Map<String, Object> payload = body == null ? Map.of() : body;

        return TenantContext.callAs(tenant, () -> {
            WorkflowOrchestrator.ExecutionEnvelope result = orchestrator.receive(
                    new WorkflowOrchestrator.RequestEnvelope(
                            tenant, RequestIds.stableUuid(id), RequestIds.stableSession(id, key),
                            tenant, UUID.randomUUID().toString(), key,
                            payload, definition.nodes(), definition.edges(), definition.startNode()));
            if (!"DUPLICATE".equals(result.status())) registry.recordExecution(tenant, key);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", result.status());
            response.put("traceId", result.traceId());
            response.put("payload", result.payload());
            response.put("createdAt", Instant.now().toString());
            return ResponseEntity.ok(response);
        });
    }

    /** 只读治理视图：只有当前租户的执行留痕可见。 */
    @GetMapping("/executions")
    public Map<String, Object> executions(
            @RequestHeader(value = "X-Tenant-Id", required = false) String tenant) {
        return registry.executionView(Tenants.require(tenant));
    }
}
