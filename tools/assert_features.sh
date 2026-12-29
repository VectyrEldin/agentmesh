#!/usr/bin/env bash
# §16.5 稳定特性矩阵「声明即需启用证据」+ §16.5 官方 GA 替换对照表（§13.2 行 1957 / §16.8）
# 虚拟线程 / Session API / ToolCallback / Jackson 3 / pgvector HNSW+iterative scan / proxy.ts /
# tsc 双线 / uuidv7() / Temporal / 授权服务器模块 / OTel starter / Spring AI 单一栈 / Modulith。
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
cd "${REPO}"

exec python3 tools/agentmesh_policy.py \
  --rules feature-adoption,spring-official \
  --scan backend frontend deploy .github/workflows gradle cli build.gradle.kts settings.gradle.kts \
  --baseline policy/version-baseline.yml --fail-on-missing-evidence
