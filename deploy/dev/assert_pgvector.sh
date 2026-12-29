#!/usr/bin/env bash
# 断言自托管 pgvector 扩展版本 >= 0.8.7（官方 advisory 安全下限）
# 依据：《开发文档》§3.2 脚本步骤 4 / §5.5 / §16.1 / §16.6；《开发流程》§3.2、§13 附录 C
set -euo pipefail

MIN_VERSION="0.8.7"
COMPOSE_FILE="deploy/dev/compose.dev.yml"
PG_DB="${AGENTMESH_PG_DB:-agentmesh}"
PG_USER="${AGENTMESH_PG_USER:-agentmesh}"

version="$(docker compose -f "${COMPOSE_FILE}" exec -T postgres \
    psql -U "${PG_USER}" -d "${PG_DB}" -tAc \
    "SELECT extversion FROM pg_extension WHERE extname = 'vector';" | tr -d '[:space:]')"

if [[ -z "${version}" ]]; then
    echo "FAIL: pgvector extension not installed (run flywayMigrate first)" >&2
    exit 1
fi

# 版本号比较：sort -V 升序取第一行，等于下限即通过
lowest="$(printf '%s\n%s\n' "${MIN_VERSION}" "${version}" | sort -V | head -n1)"
if [[ "${lowest}" != "${MIN_VERSION}" ]]; then
    echo "FAIL: pgvector ${version} < ${MIN_VERSION}" >&2
    exit 1
fi

echo "OK: pgvector ${version} >= ${MIN_VERSION}"