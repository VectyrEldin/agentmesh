package io.agentmesh.orchestrator.tenant;

import io.agentmesh.orchestrator.config.UrlDrivenDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * borrow 时设置租户 GUC，归还时 RESET 并真正关闭底层连接（§10.3）。仅依赖 JDK 内置 SQL API。
 *
 * <p>原实现有两个隐患：用字符串拼接 {@code SET app.current_tenant}；代理覆盖 close 后只 RESET
 * 不 close，导致每条连接的物理资源永不归还。此处改为参数化 {@code set_config(...)}，
 * 并在 close 时 finally 关闭 delegate，SET 失败也会立刻释放连接。
 */
@Component
public class TenantAwareDataSource implements DataSource {

    private static final String BIND_TENANT = "SELECT set_config('app.current_tenant', ?, false)";
    private static final String RESET_TENANT = "RESET app.current_tenant";

    private final DataSource delegate;

    /** 显式限定原始数据源，避免与 Boot 自动配置的 DataSource 产生注入歧义（§10.3 三层兜底）。 */
    public TenantAwareDataSource(@Qualifier("agentmeshRawDataSource") DataSource delegate) {
        this.delegate = delegate;
    }

    /** 由原始连接来源显式声明，供 SQL 出口区分离线档与真实数据库错误。 */
    public boolean isOffline() {
        return delegate instanceof UrlDrivenDataSource url && url.isOffline();
    }

    public Connection borrow() throws SQLException {
        Connection connection = delegate.getConnection();
        try {
            try (PreparedStatement statement = connection.prepareStatement(BIND_TENANT)) {
                statement.setString(1, TenantContext.current().toString());
                statement.execute();
            }
            return wrap(connection);
        } catch (SQLException | RuntimeException e) {
            try {
                connection.close();
            } catch (SQLException closeFailure) {
                e.addSuppressed(closeFailure);
            }
            throw e;
        }
    }

    private static Connection wrap(Connection connection) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("close".equals(method.getName())) {
                        try (Statement statement = connection.createStatement()) {
                            statement.execute(RESET_TENANT);
                        } finally {
                            connection.close();
                        }
                        return null;
                    }
                    try {
                        return method.invoke(connection, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    @Override public Connection getConnection() throws SQLException { return borrow(); }
    @Override public Connection getConnection(String u, String p) throws SQLException { return borrow(); }
    @Override public PrintWriter getLogWriter() throws SQLException { return delegate.getLogWriter(); }
    @Override public void setLogWriter(PrintWriter out) throws SQLException { delegate.setLogWriter(out); }
    @Override public void setLoginTimeout(int seconds) throws SQLException { delegate.setLoginTimeout(seconds); }
    @Override public int getLoginTimeout() throws SQLException { return delegate.getLoginTimeout(); }
    @Override public <T> T unwrap(Class<T> iface) throws SQLException { return delegate.unwrap(iface); }
    @Override public boolean isWrapperFor(Class<?> iface) throws SQLException { return delegate.isWrapperFor(iface); }
    @Override public Logger getParentLogger() { return Logger.getGlobal(); }
}
