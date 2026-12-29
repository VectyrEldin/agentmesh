/** 双线类型检查契约（开发文档 §4.5 / §12.2 / §16.5 行 2184）；D1 两条入口并列、不删任一。 */
export const TYPE_CHECK_LINES = ['tsc --noEmit', 'tsc6 --noEmit'] as const;
export const WORKSPACE_TYPE_CHECK = 'pnpm -r type-check' as const;
export const TS7_LINE_SHORT = 'pnpm tsc --noEmit' as const;
export const DUAL_CHECK_SCRIPT = 'scripts/dual-type-check.sh' as const;

/** 两条诊断线顺序固定；恰好两条，缺一即拒绝（§16.5 双线诊断一致性比对）。 */
export function assertDualLine(lines: readonly string[]): void {
    if (lines.length !== 2) {
        throw new Error('exactly two diagnostic lines required');
    }
    if (lines[0] !== TYPE_CHECK_LINES[0] || lines[1] !== TYPE_CHECK_LINES[1]) {
        throw new Error('dual-line order fixed');
    }
}