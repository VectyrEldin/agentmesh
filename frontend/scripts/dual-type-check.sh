#!/usr/bin/env bash
# 双线类型检查 + 诊断一致性比对（开发文档 §4.5 / §12.2 / §16.5 行 2184；开发流程 §4.3）
# 由 pnpm -r type-check 调用；本阶段仅给出规格文本，命令由用户本机执行。
set -euo pipefail

frontend_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${frontend_root}"

ts7_log="$(mktemp)"
ts6_log="$(mktemp)"
ts7_norm="$(mktemp)"
ts6_norm="$(mktemp)"
trap 'rm -f "${ts7_log}" "${ts6_log}" "${ts7_norm}" "${ts6_norm}"' EXIT

if ! pnpm -r exec tsc --noEmit >"${ts7_log}" 2>&1; then
  echo "FAIL: TS 7 line" >&2
  cat "${ts7_log}" >&2
  exit 1
fi
if ! pnpm -r exec tsc6 --noEmit >"${ts6_log}" 2>&1; then
  echo "FAIL: TS 6 bridge line" >&2
  cat "${ts6_log}" >&2
  exit 1
fi

# 归一化：折叠空白、去首尾空格、去空行、去重排序；两条线语义不一致即失败
normalize() {
  sed -E 's/[[:space:]]+/ /g; s/^ *//; s/ *$//; /^$/d' "$1" | sort -u
}
normalize "${ts7_log}" >"${ts7_norm}"
normalize "${ts6_log}" >"${ts6_norm}"

if ! diff -u "${ts7_norm}" "${ts6_norm}" >/dev/null; then
  echo "FAIL: dual-line diagnostics diverge" >&2
  diff -u "${ts7_norm}" "${ts6_norm}" >&2 || true
  exit 1
fi

echo "OK: dual-line type-check consistent (zero diagnostics on both lines)"