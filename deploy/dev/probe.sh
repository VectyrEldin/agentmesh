#!/usr/bin/env bash
# Dev-Local 探活：非部署、非生产；由 init-dev.sh 步骤 6 调用
# 依据：《开发文档》§1.3.1、§3.1、§3.2；《开发流程》§3.2 第 8 项、§4.3、§6.2
set -euo pipefail

COMPOSE_FILE="deploy/dev/compose.dev.yml"
fail() { echo "FAIL: $*" >&2; exit 1; }

echo "--- listeners (ss -lntp) ---"
ss -lntp

# 端口清单：PG 5432 / Kafka 9092 / MinIO 9000 / Redis 6379 / 网关+编排 8080
for p in 5432 9092 9000 6379 8080; do
    ss -lntp | grep -Eq ":${p}[[:space:]]" || fail "port ${p} not listening"
done

# 默认无 Qdrant 6333（仅可选性能档 profile 启用）
if ss -lntp | grep -Eq ":6333[[:space:]]"; then
    echo "INFO: Qdrant 6333 present (vector-qdrant profile active)"
fi

echo "--- orchestrator health ---"
curl -fsS http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' \
    || fail "orchestrator /actuator/health not UP"

echo "--- Redis 6379 归属断言（由本机 Redis 容器提供）---"
docker compose -f "${COMPOSE_FILE}" ps --status running --services \
    | grep -qx redis || fail "redis service not running in compose.dev.yml"
redis-cli -h 127.0.0.1 -p 6379 ping | grep -qx PONG \
    || fail "redis-cli ping on 6379 did not return PONG"
redis-cli -h 127.0.0.1 -p 6379 INFO server | grep -Eq '^redis_version:8\.' \
    || fail "6379 is not provided by Redis 8 container"

echo "--- pgvector 扩展版本断言 ---"
bash deploy/dev/assert_pgvector.sh

echo "--- 16GB 内存画像复核 ---"
[[ "${AGENTMESH_DEV_MEM_PROFILE:-}" == "16g" ]] || fail "mem profile not set"
[[ "${JAVA_TOOL_OPTIONS:-}" == *"MaxRAMPercentage=40"* ]] || fail "MaxRAMPercentage=40 missing"
[[ "${JAVA_TOOL_OPTIONS:-}" == *"UseZGC"* ]] || fail "ZGC not enabled"

echo "OK: Dev-Local probe all green (non-deployment, non-production)"