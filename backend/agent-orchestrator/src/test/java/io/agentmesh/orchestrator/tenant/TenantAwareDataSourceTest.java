package io.agentmesh.orchestrator.tenant;

import io.agentmesh.orchestrator.config.UrlDrivenDataSource;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 连接生命周期回归：旧代理 close 只 RESET、不关底层连接，会耗尽连接池。 */
class TenantAwareDataSourceTest {

    @Test
    void borrowBindsTenantAndCloseReleasesUnderlyingConnection() throws Exception {
        RecordingDataSource raw = new RecordingDataSource();
        TenantAwareDataSource ds = new TenantAwareDataSource(raw);
        UUID tenant = UUID.randomUUID();

        TenantContext.callAs(tenant, () -> {
            try (Connection ignored = ds.getConnection()) {
                assertTrue(raw.events.contains("getConnection"), "borrowed inside tenant scope");
            }
            return null;
        });

        assertTrue(raw.events.contains("set_config:" + tenant), "GUC bound with parameter");
        assertTrue(raw.events.contains("RESET app.current_tenant"), "GUC reset on close");
        assertEquals(1, raw.events.stream().filter("close"::equals).count(),
                "physical connection closed exactly once");
    }

    @Test
    void bindFailureStillReleasesConnection() {
        RecordingDataSource raw = new RecordingDataSource();
        raw.failPrepare = true;
        TenantAwareDataSource ds = new TenantAwareDataSource(raw);

        IllegalStateException wrapped = assertThrows(IllegalStateException.class,
                () -> TenantContext.callAs(UUID.randomUUID(), () -> { ds.borrow(); return null; }));
        assertTrue(wrapped.getCause() instanceof SQLException, "original SQLException preserved");
        assertTrue(raw.events.contains("close"), "connection released on bind failure");
    }

    @Test
    void offlineFlagComesFromUrlDrivenSource() {
        assertTrue(new TenantAwareDataSource(new UrlDrivenDataSource("", "", "")).isOffline());
        assertFalse(new TenantAwareDataSource(
                new UrlDrivenDataSource("jdbc:postgresql://localhost/db", "u", "p")).isOffline());
        assertFalse(new TenantAwareDataSource(new RecordingDataSource()).isOffline());
    }

    /** 只实现 borrow/close 路径所需方法，记录调用顺序。 */
    private static final class RecordingDataSource implements DataSource {
        private final List<String> events = new ArrayList<>();
        private volatile boolean failPrepare = false;
        private final Connection connection = proxy(Connection.class, (p, method, args) -> {
            switch (method.getName()) {
                case "prepareStatement" -> {
                    if (failPrepare) throw new SQLException("bind failed");
                    events.add("prepare:" + args[0]);
                    return prepared();
                }
                case "createStatement" -> {
                    events.add("statement");
                    return statement();
                }
                case "close" -> { events.add("close"); return null; }
                case "toString" -> { return "recording-connection"; }
                case "hashCode" -> { return System.identityHashCode(p); }
                case "equals" -> { return p == args[0]; }
                default -> { return defaultValue(method.getReturnType()); }
            }
        });

        private PreparedStatement prepared() {
            return proxy(PreparedStatement.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "setString" -> { events.add("set_config:" + args[1]); return null; }
                    case "execute" -> { events.add("execute"); return true; }
                    case "close" -> { events.add("prepared-close"); return null; }
                    case "toString" -> { return "recording-prepared"; }
                    default -> { return defaultValue(method.getReturnType()); }
                }
            });
        }

        private Statement statement() {
            return proxy(Statement.class, (p, method, args) -> {
                switch (method.getName()) {
                    case "execute" -> { events.add(String.valueOf(args[0])); return true; }
                    case "close" -> { events.add("statement-close"); return null; }
                    case "toString" -> { return "recording-statement"; }
                    default -> { return defaultValue(method.getReturnType()); }
                }
            });
        }

        @Override public Connection getConnection() { events.add("getConnection"); return connection; }
        @Override public Connection getConnection(String u, String p) { return getConnection(); }
        @Override public PrintWriter getLogWriter() { return null; }
        @Override public void setLogWriter(PrintWriter out) { }
        @Override public void setLoginTimeout(int seconds) { }
        @Override public int getLoginTimeout() { return 0; }
        @Override public <T> T unwrap(Class<T> iface) throws SQLException { throw new SQLException("no wrapper"); }
        @Override public boolean isWrapperFor(Class<?> iface) { return false; }
        @Override public Logger getParentLogger() { return Logger.getGlobal(); }
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        return null;
    }
}
