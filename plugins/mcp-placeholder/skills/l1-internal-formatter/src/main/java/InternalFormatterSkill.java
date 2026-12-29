package agentmesh.plugins.skill.internal;

import agentmesh.plugin.runtime.McpPlugin;

/** 本阶段唯一落地的 Skill 实现，走 L1 JPMS ModuleLayer + ServiceLoader 发现。 */
public final class InternalFormatterSkill implements McpPlugin {

    @Override
    public String id() { return "skill.internal.formatter"; }

    @Override
    public String invoke(String request) {
        return request == null ? "" : request.trim();
    }
}