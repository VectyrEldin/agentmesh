/** 运行载体符号按文档给定名声明，零测试框架 import；globals 绑定见文件 25（疑问 1 A）。 */
declare function test(name: string, body: () => void): void;

import { check, eq, expectThrows } from '../shared/FrontendTestSupport';
import { precheck, NODE_LIMIT, EXTERNAL_SYSTEM_LIMIT, BRANCH_DEPTH_LIMIT, SKILL_LINE_LIMIT }
    from './complexityPrecheck';
import type { WorkflowDefinition, WorkflowNode } from '../shared/contracts';

export function definition(nodeCount: number): WorkflowDefinition {
    const nodes: WorkflowNode[] = Array.from({ length: nodeCount }, (_, i) => ({
        id: `n-${i}`,
        kind: 'llm',
        label: `node ${i}`,
        config: {},
        position: { x: i, y: 0 }
    }));
    return { tenantId: 't-1', workflowId: 'w-1', nodes, edges: [] };
}

test('默认工作流零提示且不被阻断', () => {
    const result = precheck(definition(3));
    eq(false, result.complexityWarning, 'no warning');
    eq(0, result.findings.length, 'no findings');
    eq(false, result.blocked, 'blocked is always false');
});

test('节点数超过 20 触发提示', () => {
    eq(20, NODE_LIMIT, 'document limit');
    const result = precheck(definition(NODE_LIMIT + 1));
    eq(true, result.complexityWarning, 'warning raised');
    check(result.findings.some((f) => f.dimension === '节点数'), 'node dimension');
    eq(false, result.blocked, 'not blocked');
});

test('外部系统接入超过 3 触发提示', () => {
    const result = precheck(definition(1), { externalSystemCount: EXTERNAL_SYSTEM_LIMIT + 1 });
    check(result.findings.some((f) => f.dimension === '外部系统接入'), 'external system dimension');
});

test('条件分支嵌套过深或决策矩阵触发提示', () => {
    const byDepth = precheck(definition(1), { maxBranchDepth: BRANCH_DEPTH_LIMIT + 1 });
    const byMatrix = precheck(definition(1), { hasDecisionMatrix: true });
    check(byDepth.findings.some((f) => f.dimension === '条件分支'), 'branch depth');
    check(byMatrix.findings.some((f) => f.dimension === '条件分支'), 'decision matrix');
});

test('数据转换超 100 行或复杂 ETL 触发提示', () => {
    const byLines = precheck(definition(1), { skillLogicLines: SKILL_LINE_LIMIT + 1 });
    const byEtl = precheck(definition(1), { hasComplexEtl: true });
    check(byLines.findings.some((f) => f.dimension === '数据转换'), 'skill lines');
    check(byEtl.findings.some((f) => f.dimension === '数据转换'), 'complex etl');
});

test('错误处理 / 权限模型 / 迭代频率三维触发提示', () => {
    const r = precheck(definition(1), {
        hasSagaCompensation: true,
        hasDynamicAbac: true,
        hasCrossTenantAggregation: true,
        changesPerWeek: 2
    });
    for (const dimension of ['错误处理', '权限模型', '迭代频率']) {
        check(r.findings.some((f) => f.dimension === dimension), dimension);
    }
});

test('Agent 执行预算与向量后端切换两维触发提示', () => {
    const byBudget = precheck(definition(1), { requiresCustomBudget: true, requiresModelRouting: true });
    const byVector = precheck(definition(1), { vectorBackend: 'qdrant' });
    check(byBudget.findings.some((f) => f.dimension === 'Agent 执行预算'), 'budget dimension');
    check(byVector.findings.some((f) => f.dimension === '向量后端切换'), 'vector dimension');
    eq(false, precheck(definition(1), { vectorBackend: 'pgvector' }).complexityWarning,
        'pgvector is the default, no warning');
});

test('九维同时命中仍不阻断', () => {
    const result = precheck(definition(25), {
        externalSystemCount: 4,
        maxBranchDepth: 4,
        hasDecisionMatrix: true,
        skillLogicLines: 101,
        hasComplexEtl: true,
        hasSagaCompensation: true,
        hasDynamicAbac: true,
        hasCrossTenantAggregation: true,
        changesPerWeek: 3,
        requiresCustomBudget: true,
        requiresModelRouting: true,
        vectorBackend: 'milvus'
    });
    eq(9, result.findings.length, 'all nine dimensions');
    eq(false, result.blocked, 'still not blocked');
    check(result.findings.every((f) => f.advice.includes('转为代码式开发')), 'advice text');
});