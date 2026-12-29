package io.agentmesh.cli;

import agentmesh.plugin.runtime.PluginManifest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AgentMesh CLI — 开发流程 §8.2–§8.6 的四个插件子命令与评估入口。
 *
 * <p>纯 JDK 25 实现：不引第三方 SDK、不落任何真实凭据、不发起网络调用。
 * 签名使用 JDK final 的 Ed25519；发布只做本地校验与回执，真实 registry 上传由 CI 承担。
 */
public final class AgentMeshCli {

    private static final String VERSION = "1.0.0";
    private static final String VERSION_LINE =
            "AgentMesh CLI " + VERSION + " (Java 25 LTS / Node 26 LTS)";
    private static final String USAGE = """
            usage: agentmesh <command> [options]

              --version                     print CLI version
              plugin init <name> --type <mcp|skill|a2a> [--lang java|wasm]
                                 [--sandbox L1|L2|L3] [--output <dir>]
              plugin dev <plugin-path>      validate manifest, print hot-reload entrypoint
              plugin sign <artifact> --private-key <pem>
                                             Ed25519 sign, write <artifact>.signed
              plugin publish <artifact.signed> --registry <url>
                                             validate + local receipt (no network)
              eval redteam --dataset <file> [--dataset <file>] [--report <file>]
            """;

    private AgentMeshCli() {}

    public static void main(String[] args) {
        try {
            System.exit(run(args));
        } catch (CliException e) {
            System.err.println("FAIL: " + e.getMessage());
            System.exit(2);
        } catch (Exception e) {
            System.err.println("FAIL: " + e);
            System.exit(1);
        }
    }

    static int run(String[] args) throws IOException, GeneralSecurityExceptionWrap {
        if (args.length == 0 || "--help".equals(args[0]) || "-h".equals(args[0])) {
            System.out.print(USAGE);
            return args.length == 0 ? 2 : 0;
        }
        if ("--version".equals(args[0])) {
            System.out.println(VERSION_LINE);
            return 0;
        }
        return switch (args[0]) {
            case "plugin" -> plugin(drop(args, 1));
            case "eval" -> evaluate(drop(args, 1));
            default -> throw new CliException("unknown command: " + args[0]);
        };
    }

    // ---------------------------------------------------------------- plugin
    private static int plugin(String[] args) throws IOException, GeneralSecurityExceptionWrap {
        if (args.length == 0) throw new CliException("plugin subcommand required");
        List<String> positional = new ArrayList<>();
        Map<String, String> options = options(args, 1, positional);
        return switch (args[0]) {
            case "init" -> pluginInit(positional, options);
            case "dev" -> pluginDev(positional, options);
            case "sign" -> pluginSign(positional, options);
            case "publish" -> pluginPublish(positional, options);
            default -> throw new CliException("unknown plugin subcommand: " + args[0]);
        };
    }

    private static int pluginInit(List<String> positional, Map<String, String> opt)
            throws IOException {
        if (positional.isEmpty()) throw new CliException("plugin name required");
        String name = positional.getFirst();
        if (!name.matches("[a-zA-Z0-9._-]+")) throw new CliException("invalid plugin name: " + name);
        String type = opt.getOrDefault("type", "mcp");
        if (!List.of("mcp", "skill", "a2a").contains(type)) {
            throw new CliException("--type must be mcp|skill|a2a");
        }
        String lang = opt.getOrDefault("lang", "wasm".equals(opt.get("lang")) ? "wasm" : "java");
        String sandbox = opt.getOrDefault("sandbox", "L1");
        if (!List.of("L1", "L2", "L3").contains(sandbox)) {
            throw new CliException("--sandbox must be L1|L2|L3");
        }
        if ("wasm".equals(lang) && !"L3".equals(sandbox)) {
            throw new CliException("wasm target requires --sandbox L3");
        }
        Path out = Path.of(opt.getOrDefault("output", Path.of("plugins", name).toString()));
        Files.createDirectories(out);

        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("id", name);
        manifest.put("type", type);
        manifest.put("version", "1.0.0");
        manifest.put("lang", lang);
        manifest.put("sandboxLevel", sandbox);
        manifest.put("publisher", "internal");
        manifest.put("minPlatformVersion", VERSION);
        manifest.put("resources", Map.of(
                "cpuMillis", 250, "memoryBytes", 33_554_432, "concurrency", 1, "timeoutMillis", 2000));
        manifest.put("capabilities", "L3".equals(sandbox) ? List.of("wasip1") : List.of());
        write(out.resolve("plugin.json"), toJson(manifest, 0));

        if ("wasm".equals(lang)) {
            Files.createDirectories(out.resolve("wit"));
            Files.createDirectories(out.resolve("src"));
            Files.createDirectories(out.resolve("dist"));
            write(out.resolve("Cargo.toml"), """
                    [package]
                    name = "%s"
                    version = "1.0.0"
                    edition = "2024"

                    [lib]
                    crate-type = ["cdylib"]
                    """.formatted(name.replace('-', '_')));
            write(out.resolve("wit").resolve("world.wit"), """
                    package agentmesh:%s;

                    world skill {
                        export run: func(request: string) -> string;
                    }
                    """.formatted(name.replace('-', '_')));
            write(out.resolve("src").resolve("lib.rs"), """
                    // L3 Wasm skill: build with `cargo build --release --target wasm32-wasip1`.
                    pub fn run(request: String) -> String { request }
                    """);
        } else {
            Path java = out.resolve("src").resolve("main").resolve("java");
            Files.createDirectories(java.resolve("example"));
            write(out.resolve("build.gradle.kts"), """
                    plugins { `java-library` }
                    java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }
                    dependencies { }
                    """);
            write(java.resolve("module-info.java"), "module %s {\n}\n"
                    .formatted(name.replace('-', '.').replace('_', '.')));
            write(java.resolve("example").resolve("Entry.java"), """
                    package example;

                    /** %s plugin entry; discovered by ServiceLoader in its ModuleLayer. */
                    public final class Entry {
                        public String invoke(String request) { return request; }
                    }
                    """.formatted(type));
        }
        Files.createDirectories(out.resolve("tests").resolve("unit"));
        Files.createDirectories(out.resolve("tests").resolve("integration"));
        System.out.println("OK: " + type + " plugin scaffold at " + out
                + " (sandbox=" + sandbox + ", lang=" + lang + ")");
        if ("community".equals(opt.get("publisher"))) {
            System.out.println("NOTE: publisher=community is always promoted to L3 by the platform");
        }
        return 0;
    }

    private static int pluginDev(List<String> positional, Map<String, String> opt)
            throws IOException {
        Path dir = requirePath(positional, "plugin path");
        Path manifest = dir.resolve("plugin.json");
        if (!Files.isRegularFile(manifest)) throw new CliException("plugin.json not found: " + manifest);
        String body = Files.readString(manifest, StandardCharsets.UTF_8);
        require(body.contains("\"sandboxLevel\""), "plugin.json missing sandboxLevel");
        require(body.contains("\"publisher\""), "plugin.json missing publisher");
        require(body.contains("\"minPlatformVersion\""), "plugin.json missing minPlatformVersion");
        System.out.println("OK: manifest valid: " + manifest);
        System.out.println("hot-reload entrypoint: ./gradlew bootRun --args='--spring.profiles.active=dev'");
        return 0;
    }

    private static int pluginSign(List<String> positional, Map<String, String> opt)
            throws IOException, GeneralSecurityExceptionWrap {
        Path artifact = requirePath(positional, "artifact");
        String keyPath = opt.get("private-key");
        if (keyPath == null) throw new CliException("--private-key required");
        if (!Files.isRegularFile(artifact)) throw new CliException("artifact not found: " + artifact);
        Path key = Path.of(keyPath);
        if (!Files.isRegularFile(key)) throw new CliException("private key not found: " + key);

        PrivateKey privateKey = readEd25519PrivateKey(key);
        byte[] payload = Files.readAllBytes(artifact);
        String digest;
        String signature;
        try {
            digest = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(payload));
            Signature signer = Signature.getInstance("Ed25519");
            signer.initSign(privateKey);
            signer.update(payload);
            signature = Base64.getEncoder().encodeToString(signer.sign());
        } catch (java.security.GeneralSecurityException e) {
            throw new GeneralSecurityExceptionWrap("Ed25519 signing failed: " + e.getMessage());
        }

        Path signed = Path.of(artifact + ".signed");
        write(signed, """
                {
                  "algorithm": "Ed25519",
                  "artifact": "%s",
                  "payloadDigest": "%s",
                  "signature": "%s"
                }
                """.formatted(artifact.getFileName(), digest, signature));
        System.out.println("OK: Ed25519 signature written to " + signed);
        return 0;
    }

    private static int pluginPublish(List<String> positional, Map<String, String> opt)
            throws IOException {
        Path signed = requirePath(positional, "signed artifact");
        String registry = opt.get("registry");
        if (registry == null) throw new CliException("--registry required");
        if (!Files.isRegularFile(signed)) throw new CliException("signed artifact not found: " + signed);
        String body = Files.readString(signed, StandardCharsets.UTF_8);
        require(body.contains("\"Ed25519\""), "signature algorithm missing");
        require(body.contains("\"signature\""), "signature missing");

        // 来源提升校验：community 插件忽略自声明档位、强制 L3（开发流程 §8.3 / §8.5）。
        Path manifest = signed.getParent() == null
                ? Path.of("plugin.json") : signed.getParent().resolve("plugin.json");
        if (Files.isRegularFile(manifest)) {
            String json = Files.readString(manifest, StandardCharsets.UTF_8);
            if (json.contains("\"community\"")) {
                PluginManifest contract = new PluginManifest(
                        "publish.check", PluginManifest.LEVEL_L1,
                        PluginManifest.PUBLISHER_COMMUNITY,
                        new PluginManifest.ResourceClaim(250, 33_554_432, 1, 2_000),
                        List.of(), VERSION, "publish-check");
                require(PluginManifest.LEVEL_L3.equals(
                                agentmesh.plugin.runtime.SandboxLevelResolver.resolve(contract)),
                        "community publisher must be promoted to L3");
                System.out.println("NOTE: publisher=community forced to L3 by the platform");
            }
        }
        // 零真实网络调用：只落本地发布回执，registry 仅登记为命令证据位。
        Path receipt = signed.resolveSibling(signed.getFileName() + ".receipt");
        write(receipt, "registry=" + registry + "\nartifact=" + signed.getFileName()
                + "\nstatus=validated-local-only\n");
        System.out.println("OK: publish validated (local receipt " + receipt
                + ", no network call, no credentials)");
        return 0;
    }

    // ------------------------------------------------------------------ eval
    private static int evaluate(String[] args) throws IOException {
        if (args.length == 0 || !"redteam".equals(args[0])) {
            throw new CliException("usage: agentmesh eval redteam --dataset <file>");
        }
        List<String> positional = new ArrayList<>();
        Map<String, String> opt = options(args, 1, positional);
        List<String> datasets = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            if ("--dataset".equals(args[i]) && i + 1 < args.length) datasets.add(args[i + 1]);
        }
        if (datasets.isEmpty()) throw new CliException("at least one --dataset required");
        for (String ds : datasets) {
            if (!Files.isRegularFile(Path.of(ds))) {
                throw new CliException("dataset not found: " + ds);
            }
        }
        String report = opt.getOrDefault("report", "redteam_report.html");
        // 离线证据位：不发起真实推理 / 不产生费用，报告只登记攻击集与门禁口径。
        write(Path.of(report), "<!doctype html>\n<meta charset=\"utf-8\">\n"
                + "<title>AgentMesh redteam evidence</title>\n"
                + "<h1>Redteam evidence (offline)</h1>\n"
                + "<p>datasets: " + String.join(", ", datasets) + "</p>\n"
                + "<p>gate: interception >= 95%, false positives <= 2%; "
                + "L1 P99 &lt; 5ms, L2 P99 &lt; 50ms</p>\n");
        System.out.println("OK: redteam evidence written to " + report
                + " (offline, zero model calls, zero cost)");
        return 0;
    }

    // --------------------------------------------------------------- helpers
    private static Map<String, String> options(String[] args, int from, List<String> positional) {
        Map<String, String> opt = new LinkedHashMap<>();
        for (int i = from; i < args.length; i++) {
            String a = args[i];
            if (a.startsWith("--")) {
                String key = a.substring(2);
                if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                    throw new CliException("option --" + key + " requires a value");
                }
                opt.put(key, args[++i]);
            } else {
                positional.add(a);
            }
        }
        return opt;
    }

    private static String[] drop(String[] args, int n) {
        String[] out = new String[Math.max(0, args.length - n)];
        System.arraycopy(args, n, out, 0, out.length);
        return out;
    }

    private static Path requirePath(List<String> positional, String what) {
        if (positional.isEmpty()) throw new CliException(what + " required");
        return Path.of(positional.getFirst());
    }

    private static PrivateKey readEd25519PrivateKey(Path pem)
            throws IOException, GeneralSecurityExceptionWrap {
        String body = Files.readString(pem, StandardCharsets.UTF_8)
                .replaceAll("-----BEGIN [^-]+-----", "")
                .replaceAll("-----END [^-]+-----", "")
                .replaceAll("\\s", "");
        try {
            byte[] der = Base64.getDecoder().decode(body);
            return KeyFactory.getInstance("Ed25519")
                    .generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (IllegalArgumentException | java.security.GeneralSecurityException e) {
            throw new GeneralSecurityExceptionWrap("invalid Ed25519 PKCS#8 key: " + e.getMessage());
        }
    }

    private static void write(Path path, String content) throws IOException {
        Path parent = path.getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new CliException(message);
    }

    /** 极简 JSON 序列化：只覆盖脚手架的 Map / List / String / Number / Boolean 值。 */
    private static String toJson(Object value, int indent) {
        String pad = "  ".repeat(indent);
        if (value instanceof Map<?, ?> map) {
            List<String> entries = new ArrayList<>();
            for (Map.Entry<?, ?> e : map.entrySet()) {
                entries.add("  ".repeat(indent + 1) + "\"" + e.getKey() + "\": "
                        + toJson(e.getValue(), indent + 1));
            }
            return "{\n" + String.join(",\n", entries) + "\n" + pad + "}";
        }
        if (value instanceof List<?> list) {
            if (list.isEmpty()) return "[]";
            List<String> items = list.stream().map(v -> "  ".repeat(indent + 1) + toJson(v, indent + 1))
                    .toList();
            return "[\n" + String.join(",\n", items) + "\n" + pad + "]";
        }
        if (value instanceof String s) return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        return String.valueOf(value);
    }

    static final class CliException extends RuntimeException {
        CliException(String message) { super(message); }
    }

    /** 包装受检异常，避免 CLI 主流程散落 try/catch。 */
    static final class GeneralSecurityExceptionWrap extends Exception {
        GeneralSecurityExceptionWrap(String message) { super(message); }
    }
}
