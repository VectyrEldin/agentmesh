module skill.internal.formatter {
    requires agentmesh.plugin.runtime;
    provides agentmesh.plugin.runtime.McpPlugin
            with agentmesh.plugins.skill.internal.InternalFormatterSkill;
}