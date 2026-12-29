package io.agentmesh.orchestrator.api;

import io.agentmesh.orchestrator.statemachine.GraphModel;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 已校验的工作流定义：HTTP 层只把它交给编排器，不再自己拼装图模型。
 *
 * @param view 对外只读视图（包含 id / tenantId 及原始定义字段），供 {@code GET /api/workflows} 返回
 */
public record WorkflowDefinition(
        String id,
        UUID tenantId,
        List<GraphModel.Node> nodes,
        List<GraphModel.ConditionalEdge> edges,
        GraphModel.NodeId startNode,
        Map<String, Object> view) {

    public WorkflowDefinition {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
        // JSON 允许显式 null 值，Map.copyOf 会拒绝；这里保留键并用不可变视图包装。
        view = Collections.unmodifiableMap(new LinkedHashMap<>(view));
    }
}
