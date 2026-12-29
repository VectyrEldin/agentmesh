package io.agentmesh.orchestrator.api;

import io.agentmesh.orchestrator.statemachine.ConditionExpression;
import io.agentmesh.orchestrator.statemachine.GraphModel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * HTTP 请求体 → 已校验的 {@link WorkflowDefinition}。
 *
 * <p>原先这些解析、边引用校验、条件表达式编译都散落在 controller 的私有静态方法里，
 * 且用 {@code "null".equals(String.valueOf(null))} 兜底，语义脆弱。此处收口为单一无状态解析器。
 */
public final class WorkflowDefinitionParser {

    private static final String NODE_NOT_FOUND = "NODE_NOT_FOUND";
    private static final String INVALID_DEFINITION = "INVALID_DEFINITION";

    public WorkflowDefinition parse(Map<String, Object> body, UUID tenantId) {
        if (body == null) throw invalid("request body required");

        List<Map<String, Object>> rawNodes = asMaps(body.get("nodes"));
        List<Map<String, Object>> rawEdges = asMaps(body.get("edges"));
        Set<String> ids = new LinkedHashSet<>();
        for (Map<String, Object> node : rawNodes) {
            String id = text(node.get("id"));
            if (id == null) throw invalid("node id required");
            if (!ids.add(id)) throw invalid("duplicate node id: " + id);
        }

        for (Map<String, Object> edge : rawEdges) {
            String from = first(edge, "from", "source");
            String to = first(edge, "to", "target");
            // 边的两端必须显式落在节点集合内；原实现漏判时把 null 序列化成字符串 "null"。
            if (from == null || !ids.contains(from) || to == null || !ids.contains(to)) {
                throw ApiException.badRequest(NODE_NOT_FOUND, "edge references unknown node");
            }
        }

        String id = text(body.get("id"));
        if (id == null) id = UUID.randomUUID().toString();

        List<GraphModel.Node> nodes = nodes(rawNodes);
        List<GraphModel.ConditionalEdge> edges = edges(rawEdges);
        GraphModel.NodeId start = startNode(body, nodes);

        Map<String, Object> view = new LinkedHashMap<>(body);
        view.put("id", id);
        view.put("tenantId", tenantId.toString());
        return new WorkflowDefinition(id, tenantId, nodes, edges, start, view);
    }

    private static List<GraphModel.Node> nodes(List<Map<String, Object>> raw) {
        List<GraphModel.Node> result = new ArrayList<>(raw.size());
        for (Map<String, Object> n : raw) {
            GraphModel.NodeType type = nodeType(text(n.getOrDefault("type", "LLM")));
            result.add(new GraphModel.Node(
                    new GraphModel.NodeId(text(n.get("id"))), type, Map.of()));
        }
        return result;
    }

    /** 未知类型沿用骨架口径回退到 LLM；大小写不敏感。 */
    private static GraphModel.NodeType nodeType(String raw) {
        if (raw == null) return GraphModel.NodeType.LLM;
        try {
            return GraphModel.NodeType.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return GraphModel.NodeType.LLM;
        }
    }

    private static List<GraphModel.ConditionalEdge> edges(List<Map<String, Object>> raw) {
        List<GraphModel.ConditionalEdge> result = new ArrayList<>(raw.size());
        for (Map<String, Object> e : raw) {
            GraphModel.NodeId from = new GraphModel.NodeId(first(e, "from", "source"));
            GraphModel.NodeId to = new GraphModel.NodeId(first(e, "to", "target"));
            String expression = first(e, "condition", "expression");
            if (expression == null || expression.isBlank()) {
                result.add(new GraphModel.ConditionalEdge(from, ctx -> true, to));
            } else {
                try {
                    result.add(ConditionExpression.edge(from, to, expression));
                } catch (IllegalArgumentException invalid) {
                    throw invalid("invalid condition: " + invalid.getMessage());
                }
            }
        }
        return result;
    }

    private static GraphModel.NodeId startNode(Map<String, Object> body, List<GraphModel.Node> nodes) {
        String start = text(body.get("startNode"));
        if (start != null && !start.isBlank()) return new GraphModel.NodeId(start);
        return nodes.isEmpty() ? null : nodes.getFirst().id();
    }

    static String first(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            String value = text(map.get(key));
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /** 只接受 JSON 对象数组，逐键做 String 化，避免 unchecked 强转在运行时炸成 ClassCastException。 */
    static List<Map<String, Object>> asMaps(Object value) {
        if (!(value instanceof List<?> list)) return List.of();
        List<Map<String, Object>> out = new ArrayList<>(list.size());
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> map)) continue;
            Map<String, Object> normalized = new LinkedHashMap<>();
            map.forEach((k, v) -> normalized.put(String.valueOf(k), v));
            out.add(normalized);
        }
        return out;
    }

    private static ApiException invalid(String message) {
        return ApiException.badRequest(INVALID_DEFINITION, message);
    }
}
