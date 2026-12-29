#!/usr/bin/env bash
# §1.4 原则 11 禁用清单逐项 grep + jdeprscan --release 25（§13.2 行 1956 / §16.8）
# 与 ./gradlew agentmeshPolicy 复用同一 no-deprecated 规则集，避免钩子 / CI / 发布前规则漂移。
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
cd "${REPO}"

python3 tools/agentmesh_policy.py \
  --rules no-deprecated \
  --scan backend frontend deploy .github/workflows gradle cli build.gradle.kts settings.gradle.kts \
  --baseline policy/version-baseline.yml --fail-on-missing-evidence

# jdeprscan 只在编译产物存在时执行；Dev-Local 未构建不误报（CI 由 ./gradlew build 先出产物）
CLASSES="backend/agent-orchestrator/build/classes/java/main"
CP_FILE="backend/agent-orchestrator/build/jdeprscan.classpath"
if [[ -d "${CLASSES}" && -f "${CP_FILE}" ]] && command -v jdeprscan >/dev/null 2>&1; then
  echo "jdeprscan: scanning compiled classes for deprecated JDK 25 API"
  jdeprscan --release 25 --class-path "$(cat "${CP_FILE}")" "${CLASSES}"
else
  echo "jdeprscan: skipped (run ./gradlew jdeprscanAll to produce classes + resolved classpath)"
fi
