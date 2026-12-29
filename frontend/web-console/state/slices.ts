import type { WorkflowDefinition, AgentBudgetView } from '../../shared/contracts';

/** UI 状态三 slice（workflow / canvas / runtime）；Zustand 绑定由官方契约执行令补齐（§2.1 / §4.5）。 */
export interface StateSlice<S> {
    readonly name: string;
    readonly initialState: S;
    patch(state: S, patch: Partial<S>): S;
}

export interface WorkflowSliceState {
    readonly definition: WorkflowDefinition | null;
    readonly dirty: boolean;
    readonly selectedNodeId: string | null;
    readonly budget: AgentBudgetView | null;
}

export const workflowSlice: StateSlice<WorkflowSliceState> = {
    name: 'workflow',
    initialState: { definition: null, dirty: false, selectedNodeId: null, budget: null },
    patch: (state, patch) => ({ ...state, ...patch })
};

export interface CanvasSliceState {
    readonly dragging: boolean;
    readonly connectingFrom: string | null;
    readonly viewport: { readonly x: number; readonly y: number; readonly zoom: number };
}

export const canvasSlice: StateSlice<CanvasSliceState> = {
    name: 'canvas',
    initialState: { dragging: false, connectingFrom: null, viewport: { x: 0, y: 0, zoom: 1 } },
    patch: (state, patch) => ({ ...state, ...patch })
};

export interface RuntimeSliceState {
    readonly status: 'idle' | 'running' | 'completed' | 'cancelled';
    readonly traceId: string | null;
    readonly executionLog: readonly string[];
}

export const runtimeSlice: StateSlice<RuntimeSliceState> = {
    name: 'runtime',
    initialState: { status: 'idle', traceId: null, executionLog: [] },
    patch: (state, patch) => ({ ...state, ...patch })
};

/** UI 状态容器契约：只允许三 slice；服务端数据（列表 / 详情 / 模板）禁止写入（§4.5）。 */
export interface UiStoreContract {
    readonly slices: {
        readonly workflow: StateSlice<WorkflowSliceState>;
        readonly canvas: StateSlice<CanvasSliceState>;
        readonly runtime: StateSlice<RuntimeSliceState>;
    };
}

export const UI_ONLY_KEYS = ['workflow', 'canvas', 'runtime'] as const;

export function assertUiOnly(key: string): void {
    if (!(UI_ONLY_KEYS as readonly string[]).includes(key)) {
        throw new Error('server data must stay in the server-data layer');
    }
}

/** 列表 / 详情 / 模板走服务端数据层；TanStack Query 绑定由官方契约执行令补齐（§2.1 / §4.5）。 */
export interface WorkflowSummary {
    readonly workflowId: string;
    readonly name: string;
    readonly updatedUtc: string;
}

export interface ServerDataQuery<T> {
    readonly key: readonly string[];
    fetch(signal: AbortSignal): Promise<T>;
}

export interface ServerDataClientContract {
    workflowList(tenantId: string): ServerDataQuery<readonly WorkflowSummary[]>;
    workflowDetail(tenantId: string, workflowId: string): ServerDataQuery<WorkflowDefinition | null>;
    templateList(tenantId: string): ServerDataQuery<readonly string[]>;
}