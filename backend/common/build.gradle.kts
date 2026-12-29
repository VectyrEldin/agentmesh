plugins {
    `java-library`
}

description = "Cross-module ports: AgentRuntime / SharedStatePort / AccelerationCachePort / VectorStoreAdapter / SandboxExecutor (§2.1)"

dependencies {
    // AgentRuntime.stream() exposes a reactive token stream; consumers inherit it transitively.
    api(libs.reactor.core)
}
