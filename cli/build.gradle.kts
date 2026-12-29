// AgentMesh CLI（开发流程 §8.2）：./gradlew :cli:installDist 产出 bin/agentmesh-cli
plugins {
    java
    application
}

description = "AgentMesh CLI: plugin init / dev / sign / publish and eval redteam"

dependencies {
    implementation(project(":backend:plugin-runtime"))

    testImplementation(platform(libs.spring.boot.dependencies))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "io.agentmesh.cli.AgentMeshCli"
    applicationName = "agentmesh-cli"
}

tasks.withType<JavaExec>().configureEach {
    workingDir = rootProject.projectDir
}
