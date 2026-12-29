-- AgentMesh Phase 1 初始迁移（Dev-Local / Dep-B / Dep-C / Dep-D 同一份 DDL）
-- 依据：《开发文档》§3.2、§4.2、§5.1、§5.2、§5.5、§10.2、§10.3、§16.1、§16.5
-- 约束：零预览 / 零实验 / 零废弃；PG 18 与 pgvector >= 0.8.7 安全下限由 assert_pgvector.sh 复核

-- 1) 向量扩展：创建 + 升级（§3.2 脚本步骤 4 / §5.5 版本与安全下限）
CREATE EXTENSION IF NOT EXISTS vector;
ALTER EXTENSION vector UPDATE;

-- 2) 核心表（§4.2）；主键用 PG 18 时间有序 uuidv7()（§5.1 / §16.5）
CREATE TABLE workflows (
                           id          UUID PRIMARY KEY DEFAULT uuidv7(),
                           tenant_id   UUID NOT NULL,
                           name        VARCHAR(255) NOT NULL,
                           definition  JSONB NOT NULL,
                           version     INTEGER DEFAULT 1,
                           created_by  UUID NOT NULL,
                           created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                           updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_workflows_tenant ON workflows(tenant_id);
CREATE INDEX idx_workflows_definition_gin ON workflows USING GIN (definition);

CREATE TABLE prompt_versions (
                                 id          UUID PRIMARY KEY DEFAULT uuidv7(),
                                 workflow_id UUID REFERENCES workflows(id),
                                 version     INTEGER NOT NULL,
                                 content     TEXT NOT NULL,
                                 hash        VARCHAR(64) NOT NULL,          -- SHA-256
                                 created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                 UNIQUE(workflow_id, version)
);

CREATE TABLE token_costs (
                             id            BIGSERIAL,
                             tenant_id     UUID NOT NULL,
                             workflow_id   UUID,
                             agent_id      UUID,
                             model         VARCHAR(128),
                             input_tokens  INTEGER,
                             output_tokens INTEGER,
                             cost_usd      DECIMAL(10,6),
                             created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                             PRIMARY KEY (id, created_at)
) PARTITION BY RANGE (created_at);

CREATE TABLE audit_logs (
                            id          BIGSERIAL,
                            tenant_id   UUID NOT NULL,
                            user_id     UUID,
                            action      VARCHAR(128),
                            resource    VARCHAR(255),
                            detail      JSONB,
                            created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                            PRIMARY KEY (id, created_at)
) PARTITION BY RANGE (created_at);

-- 分区父表建好即可；pg_partman create_parent 与手工分区二选一，禁止同时生效（§5.2）。
-- Dev-Local 不要求备份 / 分区滚动 SLO（§3.6）；生产档由 R__partitions.sql 或 pg_partman 承接。

-- 3) 会话事件表（R2）：模型由 Spring AI 2.1.x Session API 承接，
--    本表仅作 SessionPort 的 PG 持久化适配 + 租户级作用域绑定（§1.3 口径说明 / §2.1 / §10.3）
--    三键 tenant_id + workflow_id + session_id 强制绑定；幂等靠 PG 唯一约束 INSERT ... ON CONFLICT（§4.7）
CREATE TABLE session_events (
                                id           UUID PRIMARY KEY DEFAULT uuidv7(),
                                tenant_id    UUID NOT NULL,
                                workflow_id  UUID NOT NULL,
                                session_id   UUID NOT NULL,
                                event_id     VARCHAR(128) NOT NULL,
                                event_type   VARCHAR(64) NOT NULL,
                                payload      JSONB NOT NULL,
                                created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                CONSTRAINT uq_session_events_scope UNIQUE (tenant_id, workflow_id, session_id, event_id)
);
CREATE INDEX idx_session_events_scope ON session_events(tenant_id, workflow_id, session_id, created_at);

-- 4) 向量表：默认 pgvector，halfvec 半精度存储 + 表达式索引（§5.5）
--    占位维度 1536（阶段 0 授权「自行假设占位实现项」，按实际 embedding 模型调整）
CREATE TABLE workflow_embeddings (
                                     id           UUID PRIMARY KEY DEFAULT uuidv7(),
                                     tenant_id    UUID NOT NULL,
                                     workflow_id  UUID NOT NULL,
                                     doc_id       VARCHAR(255) NOT NULL,
                                     embedding    halfvec(1536) NOT NULL,
                                     content      TEXT,
                                     created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                     CONSTRAINT uq_embeddings_doc UNIQUE (tenant_id, workflow_id, doc_id)
);

-- HNSW 为默认索引（召回优先）；变更参数须 REINDEX CONCURRENTLY（§5.5）
CREATE INDEX idx_embeddings_hnsw
    ON workflow_embeddings
    USING hnsw (embedding halfvec_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- 二值量化 + 原向量重排由 PgVectorAdapter 在检索侧执行（§5.5）
-- 过滤下推：hnsw.iterative_scan / hnsw.max_scan_tuples 为 pgvector >= 0.8.0 正式特性，
-- 由 PgVectorAdapter 在每次 ANN 查询事务内 SET LOCAL；配置落点见 application.yml（§16.5 证据位）
-- 混合检索：稠密走本索引，稀疏走 PG 全文检索 tsvector + GIN，用 RRF 融合（§5.5，不引入新组件）

-- 5) 行级安全：与 §10.3 三层兜底（StatementInspector / 连接级 GUC / RLS）配套（§10.2）
ALTER TABLE workflows            ENABLE ROW LEVEL SECURITY;
ALTER TABLE prompt_versions      ENABLE ROW LEVEL SECURITY;
ALTER TABLE token_costs          ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs           ENABLE ROW LEVEL SECURITY;
ALTER TABLE session_events       ENABLE ROW LEVEL SECURITY;
ALTER TABLE workflow_embeddings  ENABLE ROW LEVEL SECURITY;

CREATE POLICY p_tenant_workflows ON workflows
    USING (tenant_id = current_setting('app.current_tenant', true)::uuid);
CREATE POLICY p_tenant_sessions ON session_events
    USING (tenant_id = current_setting('app.current_tenant', true)::uuid);
CREATE POLICY p_tenant_embeddings ON workflow_embeddings
    USING (tenant_id = current_setting('app.current_tenant', true)::uuid);
CREATE POLICY p_tenant_audit ON audit_logs
    USING (tenant_id = current_setting('app.current_tenant', true)::uuid);
CREATE POLICY p_tenant_costs ON token_costs
    USING (tenant_id = current_setting('app.current_tenant', true)::uuid);