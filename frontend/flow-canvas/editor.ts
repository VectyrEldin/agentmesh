import type {
    WorkflowDefinition, WorkflowNode, WorkflowEdge, CanvasIdFactory
} from '../shared/contracts';
import { descriptorFor } from './nodeRegistry';

/** 节点拖拽：位置变更只写 UI 状态，服务端数据不进入（应用场景 §13.1 / 开发文档 §2.1 / §4.5）。 */
export interface DragEvent {
    readonly nodeId: string;
    readonly x: number;
    readonly y: number;
}

export interface CanvasDragHandler {
    onDragStart(event: DragEvent): void;
    onDragMove(event: DragEvent): void;
    onDragStop(event: DragEvent): void;
}

export function applyDrag(
    definition: WorkflowDefinition,
    event: DragEvent
): WorkflowDefinition {
    return {
        ...definition,
        nodes: definition.nodes.map((n) =>
            n.id === event.nodeId
                ? { ...n, position: { x: event.x, y: event.y } }
                : n
        )
    };
}

/** 条件分支：表达式编辑器产出 WorkflowEdge.condition（应用场景 §13.1）。 */
export interface ConditionDraft {
    readonly sourceNodeId: string;
    readonly targetNodeId: string;
    readonly expression: string;
}

export function buildConditionalEdge(
    draft: ConditionDraft,
    idFactory: CanvasIdFactory
): WorkflowEdge {
    const expression = draft.expression.trim();
    if (!expression) throw new Error('condition expression required');
    return {
        id: idFactory.edgeId(),
        source: draft.sourceNodeId,
        target: draft.targetNodeId,
        condition: expression
    };
}

/** 节点属性面板：选插件 + 填参 + 提示词版本选择器 + 审批节点（应用场景 §13.1）。 */
export interface PropertyPanelState {
    readonly selected: WorkflowNode | null;
    readonly pluginId: string;
    readonly arguments: Readonly<Record<string, unknown>>;
    readonly promptVersion: string;
    readonly approverRole: string;
}

export interface PropertyPanelHandler {
    select(node: WorkflowNode): void;
    setPlugin(pluginId: string): void;
    setArguments(args: Readonly<Record<string, unknown>>): void;
    setPromptVersion(version: string): void;
    setApproverRole(role: string): void;
    commit(): WorkflowNode;
}

export function panelFieldsFor(kind: WorkflowNode['kind']): readonly string[] {
    const descriptor = descriptorFor(kind);
    if (!descriptor) return [];
    return descriptor.supportsCondition
        ? ['expression', 'plugin', 'arguments']
        : ['plugin', 'arguments', 'promptVersion', 'approverRole'];
}