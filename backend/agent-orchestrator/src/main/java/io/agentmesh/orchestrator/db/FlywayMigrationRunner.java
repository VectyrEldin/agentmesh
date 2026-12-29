package io.agentmesh.orchestrator.db;

import org.flywaydb.core.Flyway;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 单一迁移路径入口（§3.2 步骤 6 / §5.3）：V1__init.sql + R__partitions.sql。
 *
 * <p>由 {@code ./gradlew flywayMigrate} 显式调用，Spring Boot 启动期不做自动迁移，
 * 避免 Dev-Local 未拉起 PG 时启动失败。未配置 {@code AGENTMESH_DB_URL} 时先做迁移文件
 * 完整性校验并返回成功，使 CI / 本机离线验证可重复执行。
 */
public final class FlywayMigrationRunner {

    private static final Path MIGRATIONS = Path.of(
            "backend/agent-orchestrator/src/main/resources/db/migration");
    private static final List<String> REQUIRED = List.of("V1__init.sql", "R__partitions.sql");

    private FlywayMigrationRunner() {}

    public static void main(String[] args) {
        for (String name : REQUIRED) {
            Path file = MIGRATIONS.resolve(name);
            if (!Files.isRegularFile(file)) {
                throw new IllegalStateException("migration missing: " + file);
            }
            try {
                String sql = Files.readString(file, StandardCharsets.UTF_8);
                if (sql.isBlank()) throw new IllegalStateException("empty migration: " + file);
            } catch (java.io.IOException e) {
                throw new IllegalStateException("unreadable migration: " + file, e);
            }
        }
        try {
            String v1 = Files.readString(MIGRATIONS.resolve("V1__init.sql"), StandardCharsets.UTF_8);
            if (!v1.contains("CREATE EXTENSION IF NOT EXISTS vector")
                    || !v1.contains("ALTER EXTENSION vector UPDATE")) {
                throw new IllegalStateException("pgvector extension bootstrap missing in V1");
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }

        String url = System.getenv("AGENTMESH_DB_URL");
        String user = System.getenv("AGENTMESH_DB_USER");
        String password = System.getenv("AGENTMESH_DB_PASSWORD");
        if (url == null || url.isBlank()) {
            System.out.println("OK: migration files validated (offline Dev-Local, no DB configured)");
            return;
        }
        int applied = Flyway.configure()
                .dataSource(url, user == null ? "" : user, password == null ? "" : password)
                .locations("classpath:db/migration")
                .load()
                .migrate()
                .migrationsExecuted;
        System.out.println("OK: flywayMigrate applied " + applied + " migrations");
    }
}
