declare function test(name: string, body: () => void | Promise<void>): void;

import { check, eq, deepEq, expectThrows } from '../shared/FrontendTestSupport';
import config from './next.config';
import { proxy } from './proxy';
import { publishWorkflow } from './app/workflows/actions';
import { UI_ONLY_KEYS, assertUiOnly, workflowSlice, canvasSlice, runtimeSlice }
    from './state/slices';
import { publishWorkflow as _reexportGuard } from './app/workflows/actions';
import {
    TYPE_CHECK_LINES, WORKSPACE_TYPE_CHECK, TS7_LINE_SHORT, DUAL_CHECK_SCRIPT, assertDualLine
} from '../scripts/typeCheckContract';
import {
    VITEST_LINE, RUN_SCRIPT, COVERAGE_ENTRY, PROD_DEPLOY_PRUNE, FRONTEND_TEST_RUNTIME
} from '../vitest.contract';
import type { WorkflowDefinition, WorkflowNode, ProxyRequest } from '../shared/contracts';

function definition(nodeCount: number): WorkflowDefinition {
    const nodes: WorkflowNode[] = Array.from({ length: nodeCount }, (_, i) => ({
        id: `n-${i}`, kind: 'llm', label: `node ${i}`, config: {}, position: { x: i, y: 0 }
    }));
    return { tenantId: 't-1', workflowId: 'w-1', nodes, edges: [] };
}

test('React Compiler / Cache Components / Partial Prefetching 显式启用且无额外字段', () => {
    eq(true, config.reactCompiler, 'react compiler explicit');
    eq(true, config.cacheComponents, 'cache components explicit');
    eq(true, config.partialPrefetching, 'partial prefetching explicit');
    deepEq(['cacheComponents', 'partialPrefetching', 'reactCompiler'],
        Object.keys(config).sort(), 'no extra config keys');
});

test('proxy.ts 校验租户头并透传 UTC 标记', () => {
    const missing: ProxyRequest = { headers: {}, pathname: '/api/workflows' };
    const denied = proxy(missing);
    eq(false, denied.proceed, 'missing tenant denied');
    eq(400, denied.status, 'status 400');

    const allowed = proxy({ headers: { 'x-tenant-id': 't-1' }, pathname: '/api/workflows' });
    eq(true, allowed.proceed, 'tenant claim proceeds');
    eq('t-1', allowed.headers?.['x-tenant-id'], 'tenant header propagated');
    check((allowed.headers?.['x-request-utc'] ?? '').length > 0, 'utc header present');
});

test('UI 状态只允许三 slice，服务端数据不得写入', () => {
    deepEq(['workflow', 'canvas', 'runtime'], [...UI_ONLY_KEYS], 'three slices');
    eq('workflow', workflowSlice.name, 'workflow slice');
    eq('canvas', canvasSlice.name, 'canvas slice');
    eq('runtime', runtimeSlice.name, 'runtime slice');
    assertUiOnly('workflow');
    expectThrows(() => assertUiOnly('workflowList'), 'server data rejected');
});

test('双线类型检查契约固定且两条验收入口并列', () => {
    assertDualLine(TYPE_CHECK_LINES);
    expectThrows(() => assertDualLine(['tsc --noEmit']), 'single line rejected');
    eq('pnpm -r type-check', WORKSPACE_TYPE_CHECK, 'workspace entry');
    eq('pnpm tsc --noEmit', TS7_LINE_SHORT, 'ts7 short entry (D1)');
    eq('scripts/dual-type-check.sh', DUAL_CHECK_SCRIPT, 'consistency script');
});

test('测试运行载体契约只登记要求、不声明启用', () => {
    eq('5.x', VITEST_LINE, 'ga line');
    eq('vitest run', RUN_SCRIPT, 'run script');
    eq('pnpm -r test --coverage', COVERAGE_ENTRY, 'coverage entry');
    eq('--prod deploy', PROD_DEPLOY_PRUNE, 'prod prune');
    eq(true, FRONTEND_TEST_RUNTIME.requiresGlobals, 'globals required');
    eq(true, FRONTEND_TEST_RUNTIME.requiresBrowserMode, 'browser mode required');
    eq(true, FRONTEND_TEST_RUNTIME.requiresCoverage, 'coverage required');
    eq(true, FRONTEND_TEST_RUNTIME.requiresProdDeployPrune, 'prune required');
});

test('发布前复杂度预检写标记但不阻断发布', async () => {
    const result = await publishWorkflow(definition(25));
    eq(true, result.published, 'published stays true');
    check(result.complexityWarning !== undefined, 'complexityWarning written');
    check((result.complexityWarning?.dimensions ?? []).includes('节点数'),
        'node dimension recorded');
    check((result.complexityWarning?.advice ?? '').includes('转为代码式开发'), 'advice recorded');
    void _reexportGuard;
});