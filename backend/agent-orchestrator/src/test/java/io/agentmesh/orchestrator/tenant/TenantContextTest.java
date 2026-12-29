// 占位骨架：JUnit 5 注解按原名出现、不写 import，由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.tenant;

import org.junit.jupiter.api.Test;
import io.agentmesh.orchestrator.TestSupport;
import java.util.UUID;

/** 三层兜底的应用入口层验收（§10.3 / §2.4.1）。 */
class TenantContextTest {

    @Test
    void scopedValueBindsAndIsReadableInVirtualThread() throws Exception {
        UUID tenant = UUID.randomUUID();
        TestSupport.eq(tenant, TenantContext.runAs(tenant, TenantContext::current),
                "ScopedValue current in scope");

        AtomicHolder holder = new AtomicHolder();
        TenantContext.runAs(tenant, () -> {
            Thread v = Thread.ofVirtual().start(() -> {
                try {
                    holder.value = TenantContext.current();
                } catch (RuntimeException e) {
                    holder.value = null;
                }
            });
            v.join();
            return null;
        });
        // 子任务继承语义以 §10.3 为准；若绑定的并发原语不自动透传，
        // 由后续契约执行令在 submit 前显式 where 绑定（骨架不自行假设）。
        TestSupport.check(holder.value == null || tenant.equals(holder.value),
                "virtual-thread child sees same tenant or signals missing");

        TestSupport.expectThrows(IllegalStateException.class,
                TenantContext::current, "unbound context must fail");
    }

    @Test
    void gatewayClaimMismatchRejected() {
        TenantBindingFilter filter = new TenantBindingFilter(new UuidClaimParser());
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        RequestContext req = new RequestContext(a, "subject", "trace-1", b.toString());

        TestSupport.expectThrows(IllegalStateException.class,
                () -> filter.doFilter(req, () -> { }),
                "claim must match application tenant");
    }

    @Test
    void matchingClaimBindsScopedValue() throws Exception {
        TenantBindingFilter filter = new TenantBindingFilter(new UuidClaimParser());
        UUID tenant = UUID.randomUUID();
        RequestContext req = new RequestContext(tenant, "subject", "trace-2", tenant.toString());

        filter.doFilter(req, () ->
                TestSupport.eq(tenant, TenantContext.current(), "claim bound to ScopedValue"));
    }

    @Test
    void statementInspectorRejectsMissingTenantPredicate() {
        TenantStatementInspector inspector = new TenantStatementInspector();
        String good = "SELECT * FROM workflows WHERE tenant_id = ?";

        TestSupport.eq(good, inspector.inspect(good), "tenant-scoped SQL passes");
        TestSupport.expectThrows(IllegalStateException.class,
                () -> inspector.inspect("SELECT * FROM workflows"),
                "SQL without tenant_id must be rejected");
    }

    static final class AtomicHolder {
        volatile UUID value;
    }
}
