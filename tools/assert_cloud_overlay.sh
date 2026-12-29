#!/usr/bin/env bash
# 逐家版本天花板断言 — 占位实现薄壳（§13.2 行 1975 / 疑问 2 A / D59）
# 离线断言：五家矩阵齐备、Valkey 9.1 仅 AWS、Azure 独立版本线、国内三家各自云 Redis、
# pgvector 低于下限走降级路径；零真实云资源 / 零凭据 / 零费用。
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
SUITE="$HERE/stage7_suite.py"
CLOUD="${1:-}"

case "$CLOUD" in
  ack|tke|cce|eks|aks) ;;
  *) echo "unknown cloud: ${CLOUD:-<empty>} (expected ack|tke|cce|eks|aks)" >&2; exit 2 ;;
esac

exec python3 "$SUITE" --assert-overlay "$CLOUD"