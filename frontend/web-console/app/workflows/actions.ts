'use server';

import { precheck } from '../../../flow-canvas/complexityPrecheck';
import type { WorkflowDefinition, ComplexityWarning } from '../../../shared/contracts';

/** 发布前复杂度预检：写 complexityWarning、不强制阻断（应用场景 §13.5 系统联动段）。 */
export interface PublishResult {
    readonly published: true;
    readonly complexityWarning?: ComplexityWarning;
}

export async function publishWorkflow(
    definition: WorkflowDefinition
): Promise<PublishResult> {
    const result = precheck(definition);
    if (!result.complexityWarning) {
        return { published: true };
    }
    return {
        published: true,
        complexityWarning: {
            dimensions: result.findings.map((f) => f.dimension),
            advice: result.findings.map((f) => f.advice).join(' / ')
        }
    };
}