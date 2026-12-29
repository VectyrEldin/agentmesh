package io.agentmesh.orchestrator.tenant;

import io.agentmesh.orchestrator.config.UrlDrivenDataSource;
import io.agentmesh.orchestrator.db.PersistenceException;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** SQL 出口回归：离线兜底只在显式离线档生效，真实 DB 错误不再被吞成「成功」。 */
class TenantAwareSqlExecutorTest {

    private static final String RESERVE =
            "INSERT INTO session_events (tenant_id, workflow_id, session_id, event_id, event_type) "
                    + "VALUES (?, ?, ?, ?, 'execution.reserve') "
                    + "ON CONFLICT (tenant_id, workflow_id, session_id, event_id) DO NOTHING";
    private static final String QUERY =
            "SELECT event_id FROM session_events WHERE tenant_id = ?";

    private static TenantAwareSqlExecutor offlineExecutor() {
        return new TenantAwareSqlExecutor(
                new TenantAwareDataSource(new UrlDrivenDataSource("", "", "")),
                new TenantStatementInspector());
    }

    @Test
    void offlineLedgerReservesEachEventExactlyOnce() {
        TenantAwareSqlExecutor sql = offlineExecutor();
        Object[] scope = {UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "http-key"};

        assertEquals(1, sql.execute(RESERVE, scope));
        assertEquals(0, sql.execute(RESERVE, scope), "duplicate reserve rejected");
        assertEquals(1, sql.execute(RESERVE,
                scope[0], scope[1], scope[2], "http-key:completed"),
                "derived audit/completion event ids do not collide");
        assertTrue(sql.query(QUERY, scope[0]).isEmpty(), "offline recall is empty");
    }

    @Test
    void offlineNonConflictWritesSucceed() {
        assertEquals(1, offlineExecutor().execute(
                "INSERT INTO audit_logs (tenant_id, action) VALUES (?, ?)",
                UUID.randomUUID(), "workflow.execute"));
    }

    @Test
    void inspectorStillBlocksUnscopedSql() {
        assertThrows(IllegalStateException.class,
                () -> offlineExecutor().execute("SELECT * FROM workflows"));
    }

    @Test
    void realDatabaseFailureIsNotSwallowed() {
        DataSource broken = new FailingDataSource();
        TenantAwareSqlExecutor sql = new TenantAwareSqlExecutor(
                new TenantAwareDataSource(broken), new TenantStatementInspector());

        PersistenceException e = assertThrows(PersistenceException.class,
                () -> sql.execute(RESERVE, UUID.randomUUID(), UUID.randomUUID(),
                        UUID.randomUUID(), "key"));
        assertTrue(e.getCause() instanceof SQLException, "original SQLException chained");
    }

    private static final class FailingDataSource implements DataSource {
        @Override public Connection getConnection() throws SQLException {
            throw new SQLException("connection refused");
        }
        @Override public Connection getConnection(String u, String p) throws SQLException {
            throw new SQLException("connection refused");
        }
        @Override public PrintWriter getLogWriter() { return null; }
        @Override public void setLogWriter(PrintWriter out) { }
        @Override public void setLoginTimeout(int seconds) { }
        @Override public int getLoginTimeout() { return 0; }
        @Override public <T> T unwrap(Class<T> iface) throws SQLException { throw new SQLException("no wrapper"); }
        @Override public boolean isWrapperFor(Class<?> iface) { return false; }
        @Override public Logger getParentLogger() { return Logger.getGlobal(); }
    }
}
