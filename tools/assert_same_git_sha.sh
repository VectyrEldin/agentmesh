#!/usr/bin/env bash
# 同源 ABI + 配置 key 集合硬断言 — 占位实现薄壳（§2.3 行 336 / §13.2 行 1955 / 疑问 1 A / D47）
# 固定测试向量闭环：三档 manifest git-sha 一致 → 通过；任一不一致 → 硬失败。
# 精确 ABI / 配置 key 集合由后续官方契约执行令补齐；零真实制品读取、零签名、零 push。
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
SUITE="$HERE/stage7_suite.py"

# 文档给定入口与命令证据位（§13.2 行 1955 / 开发流程 §6.2 行 452 / 附录 C 行 1090 的签名命令并列登记）
# ./gradlew agentmeshPolicy --no-daemon
# cosign sign --yes <image>@<digest> && cosign attest --yes --predicate sbom.cdx.json --type cyclonedx <image>@<digest>

python3 "$SUITE" --assert-same-source

# 真实三档 manifest 同源硬断言（§2.3 行 336 / §13.2 行 1955）：
# 逐份读取 git_sha 字段并比较，任一漂移即硬失败；规则与 agentmeshPolicy:baseline 同源。
exec python3 "$HERE/agentmesh_policy.py" --assert-same-source