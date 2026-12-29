package io.agentmesh.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CLI 命令面回归：此前 cli 模块没有任何测试，参数解析与脚手架回归完全靠手工。 */
class AgentMeshCliTest {

    @Test
    void versionAndUsageExitsAreStable() throws Exception {
        assertEquals(0, AgentMeshCli.run(new String[]{"--version"}));
        assertEquals(0, AgentMeshCli.run(new String[]{"--help"}));
        assertEquals(2, AgentMeshCli.run(new String[]{}));
        assertThrows(AgentMeshCli.CliException.class,
                () -> AgentMeshCli.run(new String[]{"unknown"}));
    }

    @Test
    void cliVersionMatchesGradleAndFrontend() throws Exception {
        String output = capture(() -> AgentMeshCli.run(new String[]{"--version"}));
        Matcher cliVersion = Pattern.compile("AgentMesh CLI (\\d+\\.\\d+\\.\\d+)").matcher(output);
        assertTrue(cliVersion.find(), "--version must print semantic version");

        Path root = repoRoot();
        String gradle = Files.readString(root.resolve("gradle.properties"));
        Matcher gradleVersion = Pattern.compile("(?m)^version=(\\d+\\.\\d+\\.\\d+)$").matcher(gradle);
        assertTrue(gradleVersion.find(), "gradle.properties must declare a version");
        assertEquals(gradleVersion.group(1), cliVersion.group(1), "CLI and Gradle version drift");

        String frontend = Files.readString(root.resolve("frontend/package.json"));
        Matcher frontendVersion = Pattern.compile("\"version\":\\s*\"([^\"]+)\"").matcher(frontend);
        assertTrue(frontendVersion.find(), "frontend/package.json must declare a version");
        assertEquals(gradleVersion.group(1), frontendVersion.group(1), "frontend version drift");
    }

    @Test
    void initThenDevProducesValidManifest(@TempDir Path temp) throws Exception {
        Path out = temp.resolve("demo-plugin");
        assertEquals(0, AgentMeshCli.run(new String[]{
                "plugin", "init", "demo-plugin", "--type", "mcp", "--output", out.toString()}));
        assertTrue(Files.isRegularFile(out.resolve("plugin.json")), "plugin.json generated");
        String manifest = Files.readString(out.resolve("plugin.json"));
        assertTrue(manifest.contains("\"sandboxLevel\""), "sandbox level declared");
        assertTrue(manifest.contains("\"publisher\""), "publisher declared");
        assertTrue(Files.isRegularFile(out.resolve("src/main/java/module-info.java")),
                "java module scaffold");
        assertEquals(0, AgentMeshCli.run(new String[]{"plugin", "dev", out.toString()}));
    }

    @Test
    void invalidInitOptionsAreRejected(@TempDir Path temp) {
        String out = temp.toString();
        assertThrows(AgentMeshCli.CliException.class,
                () -> AgentMeshCli.run(new String[]{"plugin", "init", "bad/name", "--output", out}));
        assertThrows(AgentMeshCli.CliException.class,
                () -> AgentMeshCli.run(new String[]{"plugin", "init", "demo", "--sandbox", "L9", "--output", out}));
        assertThrows(AgentMeshCli.CliException.class,
                () -> AgentMeshCli.run(new String[]{"plugin", "init", "demo", "--lang", "wasm",
                        "--sandbox", "L1", "--output", out}));
    }

    @Test
    void evalRedteamRequiresDatasetAndWritesOfflineReport(@TempDir Path temp) throws Exception {
        assertThrows(AgentMeshCli.CliException.class,
                () -> AgentMeshCli.run(new String[]{"eval", "redteam"}));

        Path dataset = temp.resolve("cases.json");
        Files.writeString(dataset, "[]", StandardCharsets.UTF_8);
        Path report = temp.resolve("report.html");
        assertEquals(0, AgentMeshCli.run(new String[]{
                "eval", "redteam", "--dataset", dataset.toString(), "--report", report.toString()}));
        assertTrue(Files.readString(report).contains("Redteam evidence"), "offline report written");
    }

    private static Path repoRoot() {
        Path p = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (p != null && !Files.exists(p.resolve("deploy/profile.env"))) p = p.getParent();
        if (p == null) throw new AssertionError("repository root not found");
        return p;
    }

    private static String capture(ThrowingRunnable body) throws Exception {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream replacement = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(replacement);
            body.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
