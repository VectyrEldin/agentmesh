import type { WorkflowDefinition } from '../shared/contracts';

/** 应用场景 §13.5 九维复杂度预检（D3 全量）；写 complexityWarning、不强制阻断。 */
export interface ComplexityInput {
    readonly definition: WorkflowDefinition;
    readonly externalSystemCount: number;
    readonly maxBranchDepth: number;
    readonly hasDecisionMatrix: boolean;
    readonly skillLogicLines: number;
    readonly hasComplexEtl: boolean;
    readonly hasSagaCompensation: boolean;
    readonly hasDynamicAbac: boolean;
    readonly hasCrossTenantAggregation: boolean;
    readonly changesPerWeek: number;
    readonly requiresCustomBudget: boolean;
    readonly requiresModelRouting: boolean;
    readonly vectorBackend: 'pgvector' | 'qdrant' | 'milvus';
}

export interface ComplexityFinding {
    readonly dimension: string;
    readonly advice: string;
}

export interface ComplexityResult {
    readonly findings: readonly ComplexityFinding[];
    readonly complexityWarning: boolean;
    readonly blocked: false;
}

export const NODE_LIMIT = 20;
export const EXTERNAL_SYSTEM_LIMIT = 3;
export const BRANCH_DEPTH_LIMIT = 3;
export const SKILL_LINE_LIMIT = 100;
const WEEKLY_CHANGE_LIMIT = 1;
const ADVICE = '建议联系开发者定制插件 / 转为代码式开发';

export function precheck(
    definition: WorkflowDefinition,
    overrides?: Partial<Omit<ComplexityInput, 'definition'>>
): ComplexityResult {
    const input: ComplexityInput = {
        definition,
        externalSystemCount: 0,
        maxBranchDepth: 0,
        hasDecisionMatrix: false,
        skillLogicLines: 0,
        hasComplexEtl: false,
        hasSagaCompensation: false,
        hasDynamicAbac: false,
        hasCrossTenantAggregation: false,
        changesPerWeek: 0,
        requiresCustomBudget: false,
        requiresModelRouting: false,
        vectorBackend: 'pgvector',
        ...overrides
    };

    const findings: ComplexityFinding[] = [];
    const push = (dimension: string) => findings.push({ dimension, advice: ADVICE });

    if (definition.nodes.length > NODE_LIMIT) push('节点数');
    if (input.externalSystemCount > EXTERNAL_SYSTEM_LIMIT) push('外部系统接入');
    if (input.maxBranchDepth > BRANCH_DEPTH_LIMIT || input.hasDecisionMatrix) push('条件分支');
    if (input.skillLogicLines > SKILL_LINE_LIMIT || input.hasComplexEtl) push('数据转换');
    if (input.hasSagaCompensation) push('错误处理');
    if (input.hasDynamicAbac || input.hasCrossTenantAggregation) push('权限模型');
    if (input.changesPerWeek > WEEKLY_CHANGE_LIMIT) push('迭代频率');
    if (input.requiresCustomBudget || input.requiresModelRouting) push('Agent 执行预算');
    if (input.vectorBackend !== 'pgvector') push('向量后端切换');

    return { findings, complexityWarning: findings.length > 0, blocked: false };
}