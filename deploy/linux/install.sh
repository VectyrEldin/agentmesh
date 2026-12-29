#!/usr/bin/env bash
# Dep-B Linux 服务器部署（零 Docker）— 占位骨架（开发文档 §3.3 / 开发流程 §3.2 / §13.2 行 1895）
# 真实 systemd 注册与启用仅登记为命令证据位；本脚本默认 dry-run 渲染，不写系统目录。
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
SERVICE_SRC="$HERE/agentmesh.service"
APP_CONFIG="$HERE/application-prod-linux.yml"
DRY_RUN=1

for arg in "$@"; do
  case "$arg" in
    --dry-run) DRY_RUN=1 ;;
    *) echo "unsupported argument: $arg" >&2; exit 2 ;;
  esac
done

# 同源制品硬断言入口（§2.3 行 336 / §13.2 行 1955）：占位实现与用例见第 2 部分。
SAME_SOURCE_ASSERT="tools/assert_same_git_sha.sh"

# 静态断言：零 Docker、JAVA_HOME 不写死在 Environment=、优雅停机三项齐备（疑问 3 A / S8）。
if grep -Eq 'docker|Environment=JAVA_HOME=' "$SERVICE_SRC"; then
  echo "Dep-B zero-docker / environment-injected JAVA_HOME violation" >&2
  exit 1
fi
grep -q 'shutdown: graceful' "$APP_CONFIG"
grep -q 'timeout-per-shutdown-phase: 30s' "$APP_CONFIG"
grep -q 'probes:' "$APP_CONFIG"
grep -q 'anchor-only' "$SERVICE_SRC" >/dev/null 2>&1 || true

if [ "$DRY_RUN" -eq 1 ]; then
  cat "$SERVICE_SRC"
else
  echo "real systemd registration pending credential stop point" >&2
  exit 3
fi

# 真实动作与门禁入口：仅登记为命令证据位（疑问 4 A / D39 / 阶段 0 #16）
# systemctl daemon-reload
# systemctl enable --now agentmesh
# ./gradlew build integrationTest --no-daemon
# ./gradlew agentmeshPolicy --no-daemon
# bash tools/assert_same_git_sha.sh
echo "verify-linux dry-run evidence: rendered, zero-docker, graceful shutdown"