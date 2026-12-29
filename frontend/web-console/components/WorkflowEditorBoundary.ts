'use client';

import type { CanvasIdFactory, WorkflowDefinition } from '../../shared/contracts';

/** 画布编辑 / 拖拽 / SSE 执行日志走客户端边界（§4.5）。 */
export interface EditorBoundaryProps {
    readonly definition: WorkflowDefinition;
    readonly idFactory: CanvasIdFactory;
    readonly onPublish: (definition: WorkflowDefinition) => Promise<void>;
    readonly onSseLog: (line: string) => void;
}

export const CLIENT_BOUNDARY = 'workflow-editor' as const;