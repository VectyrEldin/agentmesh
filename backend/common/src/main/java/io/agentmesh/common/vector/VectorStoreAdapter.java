// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.common.vector;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 向量后端可插拔契约；默认档复用栈内 PG（§2.1 / §5.5 / §16.3 第 9 条）。 */
public interface VectorStoreAdapter {
    void upsert(VectorDocument document);
    List<SearchHit> similaritySearch(float[] query, SearchRequest request);

    record VectorDocument(UUID tenantId, UUID workflowId, String docId,
                          float[] embedding, String content, Map<String, Object> metadata) {}
    record SearchRequest(UUID tenantId, UUID workflowId, int topK,
                         double minScore, String filterExpr) {}
    record SearchHit(String docId, double score, String content) {}
}