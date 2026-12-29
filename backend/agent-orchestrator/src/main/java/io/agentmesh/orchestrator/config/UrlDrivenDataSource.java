package io.agentmesh.orchestrator.config;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * Boot 的自动 DataSource 被显式排除，这里是唯一原始连接来源（§10.3 三层兜底第一层）。
 *
 * <p>显式暴露 {@link #isOffline()}，让 SQL 出口能区分「未配置数据库的离线档」与
 * 「真实数据库报错」，不再靠捕获异常来猜运行档位。
 */
public final class UrlDrivenDataSource implements DataSource {

    static final String OFFLINE_MESSAGE = "AGENTMESH_DB_URL not configured (offline Dev-Local)";

    private final String url;
    private final String user;
    private final String password;

    public UrlDrivenDataSource(String url, String user, String password) {
        this.url = url == null ? "" : url;
        this.user = user == null ? "" : user;
        this.password = password == null ? "" : password;
    }

    public boolean isOffline() { return url.isBlank(); }

    @Override
    public Connection getConnection() throws SQLException {
        if (isOffline()) throw new SQLException(OFFLINE_MESSAGE);
        return DriverManager.getConnection(url, user, password);
    }

    @Override
    public Connection getConnection(String u, String p) throws SQLException {
        if (isOffline()) throw new SQLException(OFFLINE_MESSAGE);
        return DriverManager.getConnection(url, u, p);
    }

    @Override public PrintWriter getLogWriter() { return null; }
    @Override public void setLogWriter(PrintWriter out) { }
    @Override public void setLoginTimeout(int seconds) { }
    @Override public int getLoginTimeout() { return 0; }
    @Override public <T> T unwrap(Class<T> iface) throws SQLException {
        throw new SQLException("not a wrapper");
    }
    @Override public boolean isWrapperFor(Class<?> iface) { return false; }
    @Override public Logger getParentLogger() { return Logger.getGlobal(); }
}
