package io.agentmesh.orchestrator.api;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 租户隔离回归：旧实现的 definitions / executions 是进程级全局容器，会跨租户泄露。 */
class WorkflowRegistryTest {

    private final WorkflowRegistry registry = new WorkflowRegistry();
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();
    private final WorkflowDefinitionParser parser = new WorkflowDefinitionParser();

    private WorkflowDefinition definition(String id, UUID tenant) {
        return parser.parse(Map.of("id", id, "nodes", List.of(Map.of("id", "n1"))), tenant);
    }

    @Test
    void definitionsAreTenantScoped() {
        registry.save(a, definition("shared-id", a));
        registry.save(b, definition("other-id", b));

        assertEquals("shared-id", registry.find(a, "shared-id").id());
        assertNull(registry.find(a, "other-id"));
        assertNull(registry.find(b, "shared-id"));
        assertEquals(1, registry.views(a).size());
        assertEquals("other-id", registry.views(b).getFirst().get("id"));
        assertEquals(2, registry.tenantCount());
    }

    @Test
    void viewCarriesTenantAndId() {
        registry.save(a, definition("wf", a));
        Map<String, Object> view = registry.views(a).getFirst();
        assertEquals("wf", view.get("id"));
        assertEquals(a.toString(), view.get("tenantId"));
        assertThrows(UnsupportedOperationException.class,
                () -> view.put("id", "tampered"), "view must be immutable");
    }

    @Test
    void executionsAreTenantScopedAndSetLike() {
        registry.recordExecution(a, "key-1");
        registry.recordExecution(a, "key-1");
        registry.recordExecution(b, "key-2");

        assertEquals(1, registry.executionView(a).get("count"));
        assertEquals(List.of("key-1"), registry.executionView(a).get("idempotencyKeys"));
        assertEquals(1, registry.executionView(b).get("count"));
        assertTrue(((List<?>) registry.executionView(b).get("idempotencyKeys")).contains("key-2"));
    }

    @Test
    void capacityIsBounded() {
        for (int i = 0; i < WorkflowRegistry.MAX_DEFINITIONS_PER_TENANT; i++) {
            registry.save(a, definition("wf-" + i, a));
        }
        assertThrows(IllegalStateException.class,
                () -> registry.save(a, definition("overflow", a)));
    }
}
