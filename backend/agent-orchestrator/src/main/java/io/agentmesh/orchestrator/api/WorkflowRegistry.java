package io.agentmesh.orchestrator.api;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 租户隔离的定义 / 执行留痕登记（离线 Dev-Local 载体）。
 *
 * <p>原 controller 用两个进程级全局容器，任意租户只要猜到 id 就能读取、执行别人的工作流，
 * 且 {@code /api/executions} 会跨租户泄露幂等键。此处按 tenantId 分片，并给容量设上限，
 * 避免长时间运行时无界增长。
 */
@Component
public class WorkflowRegistry {

    /** 单租户定义 / 留痕上限；超过即拒绝写入，而不是耗尽进程内存。 */
    static final int MAX_DEFINITIONS_PER_TENANT = 1_000;
    static final int MAX_EXECUTIONS_PER_TENANT = 10_000;

    private final Map<UUID, Map<String, WorkflowDefinition>> definitions = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> executions = new ConcurrentHashMap<>();

    public String save(UUID tenant, WorkflowDefinition definition) {
        Map<String, WorkflowDefinition> owned = definitions.computeIfAbsent(tenant, k -> new ConcurrentHashMap<>());
        if (!owned.containsKey(definition.id()) && owned.size() >= MAX_DEFINITIONS_PER_TENANT) {
            throw new IllegalStateException("workflow definition capacity reached for tenant");
        }
        owned.put(definition.id(), definition);
        return definition.id();
    }

    public WorkflowDefinition find(UUID tenant, String id) {
        Map<String, WorkflowDefinition> owned = definitions.get(tenant);
        return owned == null ? null : owned.get(id);
    }

    public List<Map<String, Object>> views(UUID tenant) {
        Map<String, WorkflowDefinition> owned = definitions.get(tenant);
        if (owned == null || owned.isEmpty()) return List.of();
        List<Map<String, Object>> out = new ArrayList<>(owned.size());
        owned.values().forEach(d -> out.add(d.view()));
        return List.copyOf(out);
    }

    public void recordExecution(UUID tenant, String idempotencyKey) {
        Set<String> owned = executions.computeIfAbsent(tenant, k -> ConcurrentHashMap.newKeySet());
        if (!owned.contains(idempotencyKey) && owned.size() >= MAX_EXECUTIONS_PER_TENANT) {
            throw new IllegalStateException("execution ledger capacity reached for tenant");
        }
        owned.add(idempotencyKey);
    }

    /** 治理视图保持旧返回形状：count + idempotencyKeys。 */
    public Map<String, Object> executionView(UUID tenant) {
        Set<String> owned = executions.get(tenant);
        List<String> keys = owned == null ? List.of() : List.copyOf(owned);
        return Map.of("count", keys.size(), "idempotencyKeys", keys);
    }

    /** 仅供测试与运维诊断：当前登记的租户数。 */
    public int tenantCount() { return definitions.size(); }
}
