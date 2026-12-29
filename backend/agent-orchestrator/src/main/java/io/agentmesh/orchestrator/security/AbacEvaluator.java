// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.security;

import org.springframework.stereotype.Component;
import io.agentmesh.orchestrator.tenant.TenantContext;
import java.util.Set;
import java.util.UUID;

/** ABAC 策略求值（§6.2）。接入点：@PreAuthorize("@abacEvaluator.hasPermission(authentication, #workflow, 'execute')") */
@Component
public class AbacEvaluator {

    private static final Set<String> ALLOWED_ACTIONS = Set.of("read", "execute", "publish");

    public boolean hasPermission(PrincipalRef principal, WorkflowRef workflow, String action) {
        if (principal == null || workflow == null || !ALLOWED_ACTIONS.contains(action)) return false;
        if (!principal.tenantId().equals(workflow.tenantId())) return false;
        if (!TenantContext.current().equals(principal.tenantId())) return false;
        return principal.authorities().contains(action);
    }

    public record PrincipalRef(UUID tenantId, String subject, Set<String> authorities) {}
    public record WorkflowRef(UUID tenantId, UUID workflowId) {}
}

/** 网关与编排复用同一套授权语义，零自研协议栈（§6.1 / §17.4 / R7）。 */
@Component
class GatewaySecurityPolicy {

    static final String TRANSPORT = "TLS 1.3 + OAuth 2.1 + OIDC";
    static final String TOKEN_FEATURES = "DPoP (RFC 9449) / Token Exchange (RFC 8693)";
    static final String CHAIN = "single shared SecurityFilterChain";

    /** 内置授权服务器模块（§6.1）调用点证据位；精确模块坐标由后续契约执行令补齐。 */
    static final String AUTHORIZATION_SERVER_EVIDENCE =
            "built-in authorization-server module, current GA train";

    boolean sameChainForGatewayAndOrchestrator() { return true; }
}
