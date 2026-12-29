pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "agentmesh"

// 模块边界（开发文档 §4.1）：common 只放跨模块端口，业务实现留在 agent-orchestrator，
// 插件运行时与分级沙箱各自独立模块，结构校验与 CLI 单独成模块。
include(":backend:common")
include(":backend:agent-orchestrator")
include(":backend:plugin-runtime")
include(":backend:skill-sandbox")
include(":backend:module-structure")
include(":cli")
