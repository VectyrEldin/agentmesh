plugins {
    base
}

group = "io.agentmesh"

// 统一技术基线：JDK 25 LTS toolchain、UTF-8、JUnit Platform、GA 依赖仓库（§13.1 / §16）
subprojects {
    group = rootProject.group
    version = rootProject.version
    repositories { mavenCentral() }

    plugins.withId("java") {
        extensions.configure<JavaPluginExtension> {
            toolchain {
                languageVersion = JavaLanguageVersion.of(25)
            }
        }
        tasks.withType<JavaCompile>().configureEach {
            options.encoding = "UTF-8"
            // 三零硬约束：编译 / 测试 / 运行参数不注入任何 preview / experimental flag
            options.compilerArgs.addAll(listOf("-Xlint:deprecation"))
        }
        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
            testLogging { events("passed", "skipped", "failed") }
        }
    }
}

// ---------------- 统一门禁（§16.8）：一个入口，五条规则集 ----------------
// 预提交钩子 / verify-policy / 发布前校验都调用同一个 agentmeshPolicy。
val policyRules = "baseline,no-preview,no-deprecated,feature-adoption,spring-official"
val scanRoots = listOf("backend", "frontend", "deploy", ".github/workflows", "tools", "policy")

tasks.register<Exec>("agentmeshPolicy") {
    group = "verification"
    description = "Single policy gate: five rule sets, same rules for hooks, CI and release (§16.8)"
    workingDir = rootDir
    commandLine(listOf("python3", "tools/agentmesh_policy.py",
            "--rules", policyRules,
            "--scan", *scanRoots.toTypedArray(),
            "--baseline", "policy/version-baseline.yml",
            "--fail-on-missing-evidence"))
}

// 旧名仅作规则 ID 别名，不再注册独立 task（§16.8）；policyCheck 是文档给出的钩子入口别名。
tasks.register("policyCheck") { dependsOn("agentmeshPolicy") }

// 扫描 JDK 25 废弃 API（no-deprecated 规则集复用）；classpath 由解析后的 runtimeClasspath 提供
tasks.register<Exec>("jdeprscanAll") {
    group = "verification"
    description = "Scan compiled classes for deprecated JDK 25 API usage"
    dependsOn(":backend:agent-orchestrator:classes", ":backend:agent-orchestrator:jdeprscanClasspath")
    workingDir = rootDir
    val classes = rootDir.resolve("backend/agent-orchestrator/build/classes/java/main")
    val cpFile = rootDir.resolve("backend/agent-orchestrator/build/jdeprscan.classpath")
    doFirst {
        commandLine("jdeprscan", "--release", "25",
                "--class-path", cpFile.readText().trim(), classes.toString())
    }
    isIgnoreExitValue = false
}

tasks.register("agentmeshVerification") {
    group = "verification"
    description = "Compile, unit/integration test and policy gate in one command"
    dependsOn("build", "integrationTest", "agentmeshPolicy")
}

// ---------------- 一键验证：Java / 前端 / 评估 / 契约 / 门禁（§16.8 同源） ----------------
tasks.register<Exec>("verifyFrontend") {
    group = "verification"
    description = "Run every frontend workspace test suite"
    workingDir = rootDir.resolve("frontend")
    commandLine("pnpm", "-r", "test")
}

val evalVenvPython = rootDir.resolve("eval/.venv/bin/python")
tasks.register<Exec>("verifyEval") {
    group = "verification"
    description = "Run the offline eval suite with the local venv when available"
    workingDir = rootDir
    // 配置期捕获为 File（可序列化），避免 doFirst 闭包持有 Project 破坏 configuration cache。
    val venv = evalVenvPython
    doFirst {
        commandLine(if (venv.exists()) venv.absolutePath else "python3",
                "-m", "pytest", "eval/tests", "-q")
    }
}

tasks.register<Exec>("stage7Suite") {
    group = "verification"
    workingDir = rootDir
    commandLine("python3", "tools/stage7_suite.py")
}
tasks.register<Exec>("stage8AcceptanceSuite") {
    group = "verification"
    workingDir = rootDir
    commandLine("python3", "tools/stage8_acceptance_suite.py")
}
tasks.register<Exec>("stage8TutorialSuite") {
    group = "verification"
    workingDir = rootDir
    commandLine("python3", "tools/stage8_tutorial_suite.py")
}

tasks.register("agentmeshVerify") {
    group = "verification"
    description = "Single local command: Java build/tests, frontend tests, eval tests, contract suites, policy gate"
    dependsOn("build", "integrationTest", "verifyFrontend", "verifyEval",
            "stage7Suite", "stage8AcceptanceSuite", "stage8TutorialSuite", "agentmeshPolicy")
}

// ---------------- 文档给出的根级命令入口（保持外部使用方式兼容） ----------------
tasks.register("bootRun") { dependsOn(":backend:agent-orchestrator:bootRun") }
tasks.register("bootJar") { dependsOn(":backend:agent-orchestrator:bootJar") }
tasks.register("integrationTest") {
    dependsOn(":backend:agent-orchestrator:integrationTest",
            ":backend:plugin-runtime:test",
            ":backend:module-structure:test")
}

tasks.register("flywayMigrate") {
    group = "application"
    description = "Run the single Flyway migration path (V1__init.sql + R__partitions.sql)"
    dependsOn(":backend:agent-orchestrator:flywayMigrate")
}

tasks.register("setVersion") {
    group = "release"
    description = "Align Gradle and frontend version: ./gradlew setVersion -PnextVersion=1.0.1"
    doLast {
        val next = providers.gradleProperty("nextVersion").orElse(providers.provider { "1.0.0" }).get()
        require(Regex("""\d+\.\d+\.\d+""").matches(next)) { "semantic version required: MAJOR.MINOR.PATCH" }
        val props = rootDir.resolve("gradle.properties")
        val lines = props.readLines().filterNot { it.startsWith("version=") } + "version=$next"
        props.writeText(lines.joinToString("\n") + "\n")
        val pkg = rootDir.resolve("frontend/package.json")
        if (pkg.exists()) {
            pkg.writeText(pkg.readText().replace(Regex("\"version\":\\s*\"[^\"]*\""), "\"version\": \"$next\""))
        }
        println("version aligned to $next")
    }
}

tasks.named("build") {
    dependsOn(subprojects.map { "${it.path}:build" })
}
