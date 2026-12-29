#!/usr/bin/env bash
# §16.6 / §16.7 官方渠道 GA/LTS 漂移检测（CI version-drift job，§13.2 行 1963）
# 只认 --feed official；第三方滞后快照不进基线。基线快照为 policy/version-baseline.yml，
# 与 ./gradlew agentmeshPolicy 同源；本地运行零网络请求，CI 侧由官方 feed 刷新基线快照。
set -euo pipefail

FEED=""
FAIL_ON_MINOR=""
CHECK_FALLBACK=""

usage() {
  echo "usage: bash tools/version_drift.sh --feed official [--fail-on-minor-behind] [--check-ga-fallback]" >&2
  exit 2
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --feed)
      [[ $# -ge 2 ]] || usage
      FEED="$2"; shift 2 ;;
    --fail-on-minor-behind) FAIL_ON_MINOR="--fail-on-minor-behind"; shift ;;
    --check-ga-fallback) CHECK_FALLBACK="--check-ga-fallback"; shift ;;
    -h|--help) usage ;;
    *) echo "unknown arg: $1" >&2; usage ;;
  esac
done

[[ "${FEED}" == "official" ]] || { echo "only --feed official is accepted" >&2; usage; }

REPO="$(cd "$(dirname "$0")/.." && pwd)"
cd "${REPO}"

# shellcheck disable=SC2086
exec python3 tools/agentmesh_policy.py --drift ${FAIL_ON_MINOR} ${CHECK_FALLBACK}
