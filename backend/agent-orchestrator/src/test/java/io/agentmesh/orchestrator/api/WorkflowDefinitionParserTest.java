package io.agentmesh.orchestrator.api;

import io.agentmesh.orchestrator.statemachine.GraphModel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 请求体解析回归：边校验、别名、条件编译、null 值兼容。 */
class WorkflowDefinitionParserTest {

    private final WorkflowDefinitionParser parser = new WorkflowDefinitionParser();
    private final UUID tenant = UUID.randomUUID();

    @Test
    void missingNodeReferenceReturnsNodeNotFound() {
        ApiException e = assertThrows(ApiException.class, () -> parser.parse(Map.of(
                "nodes", List.of(),
                "edges", List.of(Map.of("from", "n1", "to", "n2"))), tenant));
        assertEquals("NODE_NOT_FOUND", e.code());
    }

    @Test
    void nullEndpointIsNotSilentlyAccepted() {
        Map<String, Object> body = Map.of(
                "nodes", List.of(Map.of("id", "a")),
                "edges", List.of(Map.of("source", "a", "target", "b")));
        assertEquals("NODE_NOT_FOUND", assertThrows(ApiException.class,
                () -> parser.parse(body, tenant)).code());
    }

    @Test
    void aliasesAndConditionsCompile() {
        WorkflowDefinition def = parser.parse(Map.of(
                "id", "wf",
                "nodes", List.of(Map.of("id", "a", "type", "mcp"),
                        Map.of("id", "b", "type", "chat")),
                "edges", List.of(Map.of("source", "a", "target", "b", "expression", "amount > 10")),
                "startNode", "a"), tenant);

        assertEquals("wf", def.id());
        assertEquals(new GraphModel.NodeId("a"), def.startNode());
        assertEquals(GraphModel.NodeType.MCP, def.nodes().getFirst().type());
        assertEquals(GraphModel.NodeType.CHAT, def.nodes().get(1).type());
        assertEquals(1, def.edges().size());
        GraphModel.WorkflowContext ctx = new GraphModel.WorkflowContext(
                tenant, UUID.randomUUID(), UUID.randomUUID(), 0, 0,
                Map.of("amount", 42), List.of());
        assertTrue(def.edges().getFirst().condition().test(ctx));
    }

    @Test
    void invalidExpressionFailsAtDefinitionTime() {
        ApiException e = assertThrows(ApiException.class, () -> parser.parse(Map.of(
                "nodes", List.of(Map.of("id", "a"), Map.of("id", "b")),
                "edges", List.of(Map.of("from", "a", "to", "b", "condition", "a ~~ b"))), tenant));
        assertEquals("INVALID_DEFINITION", e.code());
    }

    @Test
    void duplicateNodeIdsRejected() {
        ApiException e = assertThrows(ApiException.class, () -> parser.parse(Map.of(
                "nodes", List.of(Map.of("id", "a"), Map.of("id", "a"))), tenant));
        assertEquals("INVALID_DEFINITION", e.code());
    }

    @Test
    void emptyDefinitionHasNoStartAndKeepsNullValues() {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("nodes", List.of());
        body.put("edges", List.of());
        body.put("meta", null);
        WorkflowDefinition def = parser.parse(body, tenant);
        assertNull(def.startNode());
        assertTrue(def.view().containsKey("meta"), "explicit JSON null must not blow up Map.copyOf");
        assertNull(def.view().get("meta"));
    }

    @Test
    void malformedCollectionsAreIgnoredNotCrashed() {
        WorkflowDefinition def = parser.parse(Map.of(
                "nodes", List.of("not-a-map", Map.of("id", "a")),
                "edges", "not-a-list"), tenant);
        assertEquals(1, def.nodes().size());
        assertTrue(def.edges().isEmpty());
    }

    @Test
    void blankExpressionBecomesUnconditionalEdge() {
        WorkflowDefinition def = parser.parse(Map.of(
                "nodes", List.of(Map.of("id", "a"), Map.of("id", "b")),
                "edges", List.of(Map.of("from", "a", "to", "b", "condition", "  "))), tenant);
        GraphModel.WorkflowContext ctx = new GraphModel.WorkflowContext(
                tenant, UUID.randomUUID(), UUID.randomUUID(), 0, 0, Map.of(), List.of());
        assertTrue(def.edges().getFirst().condition().test(ctx));
    }

    @Test
    void unknownNodeTypeFallsBackToLlm() {
        WorkflowDefinition def = parser.parse(Map.of(
                "nodes", List.of(Map.of("id", "a", "type", "mystery"))), tenant);
        assertEquals(GraphModel.NodeType.LLM, def.nodes().getFirst().type());
    }

    @Test
    void generatedIdIsStableUuidShape() {
        WorkflowDefinition def = parser.parse(Map.of("nodes", new ArrayList<>()), tenant);
        assertEquals(def.id(), UUID.fromString(def.id()).toString());
    }
}
