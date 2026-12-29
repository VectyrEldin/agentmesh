package io.agentmesh.orchestrator.mcp;

import io.agentmesh.orchestrator.governance.AgentBudget;
import org.springframework.stereotype.Component;

/** 工具白名单：禁止运行时动态扩权；节点执行前由编排器传入当前工具名校验（§4.7）。 */
@Component
public class ToolAllowlist {
    public void guard(String toolName, AgentBudget budget) {
        if (toolName == null || !budget.allowedTools().contains(toolName)) {
            throw new IllegalArgumentException("tool not in allowedTools: " + toolName);
        }
    }
}
