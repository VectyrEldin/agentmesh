// L1/L2/L3 分级沙箱执行器与配额传递链（SandboxExecutor 统一抽象）
plugins {
    `java-library`
}

description = "Graded L1/L2/L3 sandbox executors, registry and quota-aware decorator"

dependencies {
    api(project(":backend:plugin-runtime"))
    testImplementation(platform(libs.spring.boot.dependencies))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }
