// 主编排服务：三部署档同源主产物 orchestrator.jar（§1.3.2 / §13.1）
plugins {
    java
    jacoco
    alias(libs.plugins.spring.boot)
}

description = "AgentMesh orchestrator (Spring Boot 4 GA train, Spring AI single stack)"

sourceSets {
    create("integrationTest") {
        compileClasspath += sourceSets["main"].output + configurations["testRuntimeClasspath"]
        runtimeClasspath += output + compileClasspath
    }
}

// Spring Boot 4 不再隐式引入依赖管理插件，显式声明官方 GA BOM（§16.7 组件级 GA 判定）。
dependencies {
    implementation(platform(libs.spring.boot.dependencies))
    implementation(platform(libs.spring.ai.bom))
    implementation(platform(libs.spring.cloud.dependencies))
    implementation(platform(libs.spring.modulith.bom))

    implementation(project(":backend:common"))
    implementation(project(":backend:plugin-runtime"))
    implementation(project(":backend:skill-sandbox"))

    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.opentelemetry)
    implementation(libs.spring.security.oauth2.authorization.server)
    implementation(libs.spring.ai.client.chat)
    implementation(libs.spring.modulith.core)
    implementation(libs.flyway.core)
    implementation(libs.flyway.database.postgresql)
    runtimeOnly(libs.postgresql)

    testImplementation(libs.spring.boot.starter.test)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    "integrationTestImplementation"(platform(libs.spring.boot.dependencies))
    "integrationTestImplementation"(libs.spring.boot.starter.test)
    "integrationTestRuntimeOnly"("org.junit.platform:junit-platform-launcher")
}

val integrationTest = tasks.register<Test>("integrationTest") {
    description = "Cross-module integration tests (context + workflow API)"
    group = "verification"
    testClassesDirs = sourceSets["integrationTest"].output.classesDirs
    classpath = sourceSets["integrationTest"].runtimeClasspath
    useJUnitPlatform()
    shouldRunAfter(tasks.test)
}

springBoot {
    mainClass = "io.agentmesh.orchestrator.AgentMeshApplication"
}

tasks.bootJar {
    archiveFileName = "orchestrator.jar"
}

tasks.bootRun {
    mainClass = "io.agentmesh.orchestrator.AgentMeshApplication"
    workingDir = rootProject.projectDir
    // Dev-Local：依赖由 compose.dev.yml 提供；空连接串时走内存兜底，不阻断本机可运行性。
    environment("AGENTMESH_DB_URL", System.getenv("AGENTMESH_DB_URL") ?: "")
}

// 单一迁移路径：V1__init.sql + R__partitions.sql，由 ./gradlew flywayMigrate 显式执行（§3.2 / §5.3）
tasks.register<JavaExec>("flywayMigrate") {
    group = "application"
    description = "Apply the single Flyway migration path; validates files when no DB is configured"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass = "io.agentmesh.orchestrator.db.FlywayMigrationRunner"
    workingDir = rootProject.projectDir
    listOf("AGENTMESH_DB_URL", "AGENTMESH_DB_USER", "AGENTMESH_DB_PASSWORD").forEach {
        environment(it, System.getenv(it) ?: "")
    }
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    reports { xml.required = true; html.required = false }
    dependsOn(tasks.test)
}

// jdeprscan --release 25 需要完整 runtimeClasspath 才能解析依赖类（§16.8 no-deprecated）
tasks.register("jdeprscanClasspath") {
    group = "verification"
    description = "Write the resolved runtime classpath for jdeprscanAll"
    val outputFile = layout.buildDirectory.file("jdeprscan.classpath")
    val runtimeClasspath = sourceSets["main"].runtimeClasspath
    outputs.file(outputFile)
    doLast { outputFile.get().asFile.writeText(runtimeClasspath.asPath) }
}

tasks.named("check") { dependsOn(integrationTest) }
