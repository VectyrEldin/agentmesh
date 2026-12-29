// 插件契约与运行时（JPMS ModuleLayer / 清单 / 配额 / 签名契约）
// Java 25 toolchain 与 UTF-8 由根构建统一声明（§13.1 / §16.1）。
plugins {
    `java-library`
}

description = "Plugin contract, JPMS ModuleLayer loader, manifest, quota and signature contracts"

dependencies {
    // 主源码纯 JDK（零第三方坐标、零未 GA 发布列车）；测试仅用 JUnit Platform 承载自定断言载体。
    testImplementation(platform(libs.spring.boot.dependencies))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    // 自定义断言载体由 PluginRuntimeContractTest 显式聚合后经 JUnit Platform 运行。
    useJUnitPlatform()
}
