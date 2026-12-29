// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.tenant;

import org.springframework.stereotype.Component;
import java.lang.ScopedValue;
import java.util.UUID;
import java.util.concurrent.Callable;

/** 租户上下文统一收口：JDK 25 已 final 的 ScopedValue，虚拟线程子任务自动继承（§10.3 原样）。 */
public final class TenantContext {
    private TenantContext() {}

    public static final ScopedValue<UUID> TENANT_ID = ScopedValue.newInstance();

    public static UUID current() {
        return TENANT_ID.orElseThrow(() -> new IllegalStateException("tenant context missing"));
    }

    public static <T> T runAs(
            UUID tenantId, ScopedValue.CallableOp<? extends T, ? extends Exception> task) throws Exception {
        return ScopedValue.where(TENANT_ID, tenantId).call(task);
    }

    /**
     * Web 层便捷入口：运行时异常原样抛出（交由统一异常处理器渲染），受检异常收口为
     * {@link IllegalStateException}，避免 controller 里散落 {@code catch (Exception)}。
     */
    public static <T> T callAs(UUID tenantId, Callable<T> task) {
        try {
            return ScopedValue.where(TENANT_ID, tenantId).call(task::call);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("tenant-scoped task failed", e);
        }
    }
}

/** 项目自定请求入口契约，避免绑定具体容器 API；容器侧适配由后续执行令补齐。 */
interface RequestFilter {
    void doFilter(RequestContext req, FilterChain chain) throws Exception;
}
interface FilterChain {
    void proceed() throws Exception;
}
record RequestContext(UUID tenantId, String subject, String traceId, String claimTenantId) {}

/** OIDC claim 注入 X-Tenant-Id → ScopedValue； claim 与应用上下文一致性断言（§2.4.1 / §16.5）。 */
@Component
class TenantBindingFilter implements RequestFilter {

    private final ClaimParser claims;
    TenantBindingFilter(ClaimParser claims) { this.claims = claims; }

    @Override
    public void doFilter(RequestContext req, FilterChain chain) throws Exception {
        UUID fromClaim = claims.resolveTenant(req.claimTenantId());
        if (!fromClaim.equals(req.tenantId())) {
            throw new IllegalStateException("gateway claim does not match application tenant");
        }
        TenantContext.runAs(fromClaim, () -> { chain.proceed(); return null; });
    }

    interface ClaimParser {
        UUID resolveTenant(String claimTenantId);
    }
}

@Component
class UuidClaimParser implements TenantBindingFilter.ClaimParser {
    @Override
    public UUID resolveTenant(String claimTenantId) {
        if (claimTenantId == null || claimTenantId.isBlank()) {
            throw new IllegalStateException("X-Tenant-Id claim missing");
        }
        return UUID.fromString(claimTenantId);
    }
}
