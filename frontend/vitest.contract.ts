/** 测试运行载体契约（开发文档 §4.5 / §16.1 / §16.2 / §16.5 行 2187）；零第三方 import / 坐标。 */
export const VITEST_LINE = '5.x' as const;
export const RUN_SCRIPT = 'vitest run' as const;
export const COVERAGE_ENTRY = 'pnpm -r test --coverage' as const;
export const PROD_DEPLOY_PRUNE = '--prod deploy' as const;

/** requires* 表示契约要求、非「已启用」声明；绑定由后续官方契约执行令补齐（疑问 1 A）。 */
export interface FrontendTestRuntimeContract {
    readonly requiresGlobals: boolean;
    readonly requiresBrowserMode: boolean;
    readonly requiresCoverage: boolean;
    readonly requiresProdDeployPrune: boolean;
}

export const FRONTEND_TEST_RUNTIME: FrontendTestRuntimeContract = {
    requiresGlobals: true,
    requiresBrowserMode: true,
    requiresCoverage: true,
    requiresProdDeployPrune: true
};