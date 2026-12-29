// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.vector;

import org.springframework.stereotype.Component;
import io.agentmesh.common.vector.VectorStoreAdapter;
import java.util.List;

/** 默认档：PG18 扩展；HNSW + halfvec + 迭代扫描由 SQL 侧承接（§5.5 / §16.5 行 2188）。 */
@Component
public class PgVectorAdapter implements VectorStoreAdapter {

    // 逐条执行：JDBC PreparedStatement 不接受用分号拼接的多条命令（原实现会直接报语法错）。
    private static final List<String> SESSION_TUNING = List.of(
            "SET LOCAL hnsw.iterative_scan = relaxed_order",
            "SET LOCAL hnsw.max_scan_tuples = 20000");

    private final SqlExecutor sql;
    public PgVectorAdapter(SqlExecutor sql) { this.sql = sql; }

    @Override
    public void upsert(VectorDocument document) {
        sql.execute(
                "INSERT INTO workflow_embeddings "
                        + "(tenant_id, workflow_id, doc_id, embedding, content) "
                        + "VALUES (?, ?, ?, ?::halfvec, ?) "
                        + "ON CONFLICT (tenant_id, workflow_id, doc_id) DO UPDATE "
                        + "SET embedding = EXCLUDED.embedding, content = EXCLUDED.content",
                document.tenantId(), document.workflowId(), document.docId(),
                document.embedding(), document.content());
    }

    @Override
    public List<SearchHit> similaritySearch(float[] query, SearchRequest request) {
        SESSION_TUNING.forEach(sql::execute);
        return sql.query(
                        "SELECT doc_id, 1 - (embedding <=> ?::halfvec) AS score, content "
                                + "FROM workflow_embeddings WHERE tenant_id = ? AND workflow_id = ? "
                                + "ORDER BY embedding <=> ?::halfvec LIMIT ?",
                        query, request.tenantId(), request.workflowId(), query, request.topK())
                .stream()
                .map(r -> new SearchHit(String.valueOf(r.get("doc_id")),
                        r.get("score") instanceof Number n ? n.doubleValue() : 0.0,
                        String.valueOf(r.get("content"))))
                .toList();
    }

    /** 项目自定 SQL 契约；连接池与租户 GUC 绑定由第 2 部分 TenantAwareDataSource 承接 */
    public interface SqlExecutor {
        int execute(String statement, Object... args);
        List<java.util.Map<String, Object>> query(String statement, Object... args);
    }
}
