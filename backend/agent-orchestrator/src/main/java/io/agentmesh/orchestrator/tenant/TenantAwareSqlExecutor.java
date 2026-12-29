package io.agentmesh.orchestrator.tenant;

import io.agentmesh.orchestrator.db.PersistenceException;
import io.agentmesh.orchestrator.session.SessionPort;
import io.agentmesh.orchestrator.vector.PgVectorAdapter;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 让 PgVectorAdapter 的迭代扫描与租户 GUC 走同一连接；同时承接 SessionPort 的 SQL 契约。 */
@Component
public class TenantAwareSqlExecutor
        implements PgVectorAdapter.SqlExecutor, SessionPort.Sql {

    private final TenantAwareDataSource ds;
    private final TenantStatementInspector inspector;

    public TenantAwareSqlExecutor(TenantAwareDataSource ds, TenantStatementInspector inspector) {
        this.ds = ds;
        this.inspector = inspector;
    }

    @Override
    public int execute(String statement, Object... args) {
        inspector.inspect(statement);
        return JdbcBinding.execute(ds, statement, args);
    }

    @Override
    public List<Map<String, Object>> query(String statement, Object... args) {
        inspector.inspect(statement);
        return JdbcBinding.query(ds, statement, args);
    }

    /**
     * 统一 SQL 出口：有 PG 时走真实 JDBC；仅当连接来源显式声明为离线档时才退化为内存幂等账本。
     *
     * <p>原实现把「任何 SQLException / IllegalStateException」都当离线兜底，真实的约束冲突、
     * 语法错误、连接故障被静默吞掉并返回成功，属于数据正确性风险。现在真实错误一律抛出。
     */
    static final class JdbcBinding {

        private static final OfflineLedger OFFLINE = new OfflineLedger();

        static int execute(TenantAwareDataSource ds, String statement, Object... args) {
            if (ds.isOffline()) {
                return statement.toLowerCase(Locale.ROOT).contains("on conflict")
                        ? (OFFLINE.reserve(keyOf(args)) ? 1 : 0)
                        : 1;
            }
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(statement)) {
                bind(ps, args);
                return ps.executeUpdate();
            } catch (SQLException e) {
                throw new PersistenceException("SQL execute failed: " + firstWords(statement), e);
            }
        }

        static List<Map<String, Object>> query(TenantAwareDataSource ds, String statement, Object... args) {
            if (ds.isOffline()) return List.of();
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(statement)) {
                bind(ps, args);
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    List<Map<String, Object>> rows = new ArrayList<>();
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        for (int i = 1; i <= meta.getColumnCount(); i++) {
                            row.put(meta.getColumnLabel(i), rs.getObject(i));
                        }
                        rows.add(row);
                    }
                    return List.copyOf(rows);
                }
            } catch (SQLException e) {
                throw new PersistenceException("SQL query failed: " + firstWords(statement), e);
            }
        }

        private static void bind(PreparedStatement ps, Object... args) throws SQLException {
            for (int i = 0; i < args.length; i++) {
                Object arg = args[i];
                if (arg instanceof Instant instant) {
                    ps.setTimestamp(i + 1, Timestamp.from(instant));
                } else if (arg instanceof Map<?, ?> map) {
                    ps.setString(i + 1, toJson(map));
                } else if (arg instanceof float[] vector) {
                    StringBuilder sb = new StringBuilder("[");
                    for (int j = 0; j < vector.length; j++) {
                        if (j > 0) sb.append(',');
                        sb.append(vector[j]);
                    }
                    ps.setString(i + 1, sb.append(']').toString());
                } else {
                    ps.setObject(i + 1, arg);
                }
            }
        }

        private static String toJson(Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("{");
            map.forEach((k, v) -> {
                if (sb.length() > 1) sb.append(',');
                sb.append('"').append(escape(String.valueOf(k))).append("\":");
                if (v instanceof Number || v instanceof Boolean) sb.append(v);
                else sb.append('"').append(escape(String.valueOf(v))).append('"');
            });
            return sb.append('}').toString();
        }

        private static String escape(String value) {
            return value.replace("\\", "\\\\").replace("\"", "\\\"")
                    .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
        }

        /** 幂等键取作用域四元组，忽略随调用变化的 payload。 */
        static String keyOf(Object... args) {
            return Arrays.stream(args).limit(4).map(String::valueOf)
                    .collect(java.util.stream.Collectors.joining("|"));
        }

        private static String firstWords(String statement) {
            String flat = statement.replaceAll("\\s+", " ").trim();
            return flat.length() <= 80 ? flat : flat.substring(0, 80);
        }
    }

    /** 离线档幂等账本：带 TTL 淘汰，避免进程级 Set 无界增长。 */
    static final class OfflineLedger {
        private static final long TTL_MS = java.time.Duration.ofHours(1).toMillis();
        private final ConcurrentHashMap<String, Long> reserved = new ConcurrentHashMap<>();

        boolean reserve(String key) {
            long now = System.currentTimeMillis();
            reserved.entrySet().removeIf(e -> e.getValue() <= now);
            return reserved.putIfAbsent(key, now + TTL_MS) == null;
        }
    }
}
