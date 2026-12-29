package io.agentmesh.orchestrator.tenant;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.regex.Pattern;

/** 开发期兜底：漏写 tenant_id 的 DML 立即暴露（§10.3 三层兜底第二层）。 */
@Component
public class TenantStatementInspector {

    private static final Pattern DML = Pattern.compile(
            "(?is)\\b(select|insert|update|delete)\\b");
    private static final Pattern TENANT_COLUMN = Pattern.compile(
            "(?i)\\btenant_id\\b");

    public String inspect(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new IllegalStateException("SQL statement required");
        }
        String body = stripComments(sql);
        if (DML.matcher(body).find() && !TENANT_COLUMN.matcher(body).find()) {
            throw new IllegalStateException("SQL missing tenant_id predicate: " + sql);
        }
        return sql;
    }

    /** 注释里出现 tenant_id 不应算作有效谓词。 */
    private static String stripComments(String sql) {
        return sql.replaceAll("(?s)/\\*.*?\\*/", " ")
                .replaceAll("(?m)--[^\\n]*", " ")
                .toLowerCase(Locale.ROOT);
    }
}
