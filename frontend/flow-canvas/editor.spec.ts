declare function test(name: string, body: () => void): void;

import { check, eq, deepEq, expectThrows } from '../shared/FrontendTestSupport';
import { NODE_REGISTRY, descriptorFor } from './nodeRegistry';
import { applyDrag, buildConditionalEdge, panelFieldsFor } from './editor';
import { definition } from './complexityPrecheck.spec';
import type { CanvasIdFactory } from '../shared/contracts';

const idFactory: CanvasIdFactory = {
    nodeId: () => ({ value: 'placeholder-node' }),
    edgeId: () => 'placeholder-edge'
};

test('节点注册表六类与 StateGraph 节点类型一一映射', () => {
    eq(6, NODE_REGISTRY.length, 'six kinds');
    eq(6, new Set(NODE_REGISTRY.map((d) => d.kind)).size, 'kinds unique');
    eq(6, new Set(NODE_REGISTRY.map((d) => d.stateGraphType)).size, 'graph types unique');
    for (const d of NODE_REGISTRY) {
        check(d.hasPropertyPanel, `${d.kind} has property panel`);
    }
    check(descriptorFor('condition')?.supportsCondition === true, 'condition supports branch');
    eq(undefined, descriptorFor('unknown' as 'llm'), 'unknown kind resolves to undefined');
});

test('拖拽只改位置，不改 id 与其他节点', () => {
    const before = definition(3);
    const after = applyDrag(before, { nodeId: 'n-1', x: 42, y: 7 });
    eq(42, after.nodes[1]?.position.x, 'x updated');
    eq(7, after.nodes[1]?.position.y, 'y updated');
    eq(before.nodes[1]?.id, after.nodes[1]?.id, 'id stable');
    eq(before.nodes[0]?.position.x, after.nodes[0]?.position.x, 'other node untouched');
    eq(before.nodes[2]?.position.x, after.nodes[2]?.position.x, 'other node untouched');
});

test('条件分支表达式为空即拒绝，id 来自注入契约', () => {
    expectThrows(
        () => buildConditionalEdge(
            { sourceNodeId: 'n-0', targetNodeId: 'n-2', expression: '   ' }, idFactory),
        'blank expression rejected'
    );
    const edge = buildConditionalEdge(
        { sourceNodeId: 'n-0', targetNodeId: 'n-2', expression: ' amount > 1000 ' }, idFactory);
    eq('placeholder-edge', edge.id, 'id from injected factory');
    eq('amount > 1000', edge.condition, 'expression trimmed');
    eq('n-0', edge.source, 'source');
    eq('n-2', edge.target, 'target');
});

test('属性面板字段按节点类型分流', () => {
    check(panelFieldsFor('condition').includes('expression'), 'condition has expression');
    check(panelFieldsFor('llm').includes('promptVersion'), 'llm has prompt version');
    check(panelFieldsFor('mcp-tool').includes('plugin'), 'mcp has plugin selector');
    check(panelFieldsFor('approval').includes('approverRole'), 'approval has role');
    deepEq([], panelFieldsFor('unknown' as 'llm'), 'unknown kind has no fields');
});