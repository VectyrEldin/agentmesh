// Spring Modulith 模块边界 / 依赖红线结构校验用例（R9，纯契约测试）
plugins {
    `java-library`
}

description = "Module boundary / dependency red-line contract tests (R9)"

dependencies {
    implementation(project(":backend:plugin-runtime"))
    testImplementation(platform(libs.spring.boot.dependencies))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }
