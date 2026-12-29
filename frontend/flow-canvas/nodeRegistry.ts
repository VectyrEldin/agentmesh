import type { NodeKind } from '../shared/contracts';

/** 六类画布节点与自研 StateGraph 节点类型一一映射（§4.5 / 阶段 3 文件 13）。 */
export type StateGraphNodeType =
    | 'LLM' | 'MCP' | 'SKILL' | 'CONDITION' | 'APPROVAL' | 'HUMAN_INPUT';

export interface NodeDescriptor {
    readonly kind: NodeKind;
    readonly stateGraphType: StateGraphNodeType;
    readonly label: string;
    readonly hasPropertyPanel: boolean;
    readonly supportsCondition: boolean;
    readonly defaultConfig: Readonly<Record<string, unknown>>;
}

export const NODE_REGISTRY: readonly NodeDescriptor[] = [
    { kind: 'llm', stateGraphType: 'LLM', label: 'LLM 节点', hasPropertyPanel: true,
        supportsCondition: false, defaultConfig: { promptVersion: 'current' } },
    { kind: 'mcp-tool', stateGraphType: 'MCP', label: 'MCP 工具', hasPropertyPanel: true,
        supportsCondition: false, defaultConfig: { plugin: '', arguments: {} } },
    { kind: 'skill', stateGraphType: 'SKILL', label: 'Skill', hasPropertyPanel: true,
        supportsCondition: false, defaultConfig: { skill: '', isolation: 'L1' } },
    { kind: 'condition', stateGraphType: 'CONDITION', label: '条件分支', hasPropertyPanel: true,
        supportsCondition: true, defaultConfig: { expression: '' } },
    { kind: 'approval', stateGraphType: 'APPROVAL', label: '人工审批', hasPropertyPanel: true,
        supportsCondition: false, defaultConfig: { approverRole: '' } },
    { kind: 'human-input', stateGraphType: 'HUMAN_INPUT', label: '人工输入', hasPropertyPanel: true,
        supportsCondition: false, defaultConfig: { prompt: '' } }
];

export function descriptorFor(kind: NodeKind): NodeDescriptor | undefined {
    return NODE_REGISTRY.find((d) => d.kind === kind);
}