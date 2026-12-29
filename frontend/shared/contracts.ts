/** 前端共享契约（占位骨架）：零第三方 import / 坐标，精确绑定由后续官方契约执行令补齐（阶段 4 疑问 1 A）。 */

export type NodeKind =
    | 'llm' | 'mcp-tool' | 'skill' | 'condition' | 'approval' | 'human-input';

export interface WorkflowNode {
    readonly id: string;
    readonly kind: NodeKind;
    readonly label: string;
    readonly config: Readonly<Record<string, unknown>>;
    readonly position: { readonly x: number; readonly y: number };
}

export interface WorkflowEdge {
    readonly id: string;
    readonly source: string;
    readonly target: string;
    readonly condition?: string;
}

export interface ComplexityWarning {
    readonly dimensions: readonly string[];
    readonly advice: string;
}

export interface WorkflowDefinition {
    readonly tenantId: string;
    readonly workflowId: string;
    readonly nodes: readonly WorkflowNode[];
    readonly edges: readonly WorkflowEdge[];
    readonly complexityWarning?: ComplexityWarning;
}

export interface AgentBudgetView {
    readonly maxSteps: number;
    readonly maxTokens: number;
    readonly allowedTools: readonly string[];
}

export interface NextConfigContract {
    readonly reactCompiler: boolean;
    readonly cacheComponents: boolean;
    readonly partialPrefetching: boolean;
}

export interface TailwindConfigContract {
    readonly content: readonly string[];
    readonly tokens: Readonly<Record<string, string>>;
}

export interface ProxyRequest {
    readonly headers: Readonly<Record<string, string>>;
    readonly pathname: string;
}

export interface ProxyResult {
    readonly proceed: boolean;
    readonly status?: number;
    readonly reason?: string;
    readonly headers?: Readonly<Record<string, string>>;
}

/** 时间统一 UTC + Temporal（TC39 Stage 4 / ES2026）；裸 Date 由 lint 规则禁用（§2.3 / §4.5 / §16.5）。 */
export interface UtcInstant { readonly iso: string; }

export interface UtcClock {
    now(): UtcInstant;
    fromEpochMilliseconds(value: number): UtcInstant;
}

declare const Temporal: {
    Now: { instant(): { toString(): string } };
    Instant: { fromEpochMilliseconds(value: number): { toString(): string } };
};

export const utcClock: UtcClock = {
    now: () => ({ iso: Temporal.Now.instant().toString() }),
    fromEpochMilliseconds: (value) => ({
        iso: Temporal.Instant.fromEpochMilliseconds(value).toString()
    })
};

/** 画布节点 id 占位契约：零第三方库、零自行算法；精确实现由后续官方契约执行令补齐（疑问 3 A）。 */
export interface CanvasNodeId { readonly value: string; }

export interface CanvasIdFactory {
    nodeId(): CanvasNodeId;
    edgeId(): string;
}

/** 工作流主键由 PG18 DEFAULT 生成；前端仅登记证据位，不自行实现 uuid 算法（疑问 3 A）。 */
export const PG_UUIDV7_EVIDENCE = 'workflows.id DEFAULT uuidv7()' as const;