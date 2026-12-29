package io.agentmesh.orchestrator.statemachine;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static io.agentmesh.orchestrator.statemachine.GraphModel.*;

/** §4.4 全局前置拦截器：8000 token 阈值，超阈值按节点类型选压缩策略。 */
@Component
public class ContextCompressionInterceptor implements NodeExecutionInterceptor {

    private static final int COMPRESSION_THRESHOLD = 8000;

    private final CompressionPolicyRouter router;

    public ContextCompressionInterceptor(CompressionPolicyRouter router) { this.router = router; }

    @Override
    public WorkflowContext beforeNode(Node node, WorkflowContext ctx) {
        int estimated = estimateTokens(ctx);
        if (estimated < COMPRESSION_THRESHOLD) return ctx;
        CompressionPolicy policy = router.select(node, ctx);
        // 占位：滑动窗口 / 关键节点保留 / 摘要三类策略的真实实现由后续执行令承接（§4.4 表）
        Map<String, Object> next = new HashMap<>(ctx.payload());
        next.put("compression.policy", policy.name());
        next.put("compression.estimatedTokens", estimated);
        return ctx.withPayload(next, ctx.steps(), ctx.tokens());
    }

    /** 逐条累加 UTF-8 字节数，不物化整份 payload 的 toString（大上下文下省一次整串拷贝）。 */
    static int estimateTokens(WorkflowContext ctx) {
        long bytes = 2; // "{}" 结构开销
        for (Map.Entry<String, Object> entry : ctx.payload().entrySet()) {
            bytes += utf8Length(String.valueOf(entry.getKey())) + 1;
            bytes += utf8Length(String.valueOf(entry.getValue())) + 2;
        }
        return (int) Math.max(1, bytes / 4);
    }

    private static int utf8Length(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length;
    }
}

@Component
class CompressionPolicyRouter {
    CompressionPolicy select(Node node, WorkflowContext ctx) {
        if (node.type() == NodeType.SUMMARIZE) return CompressionPolicy.SUMMARIZE;
        if (node.type() == NodeType.CHAT)    return CompressionPolicy.SLIDING_WINDOW;
        if (ctx.hasPinnedNodes())            return CompressionPolicy.RETAIN_KEY_NODES;
        return CompressionPolicy.SUMMARIZE;
    }
}
