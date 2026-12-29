// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator.security;

import org.springframework.stereotype.Component;

/** 第一层规则检测同步低延迟；第二层语义复核为独立接口（§6.3 表）。 */
public interface InjectionDetectionService {
    DetectionResult scan(String input);

    record DetectionResult(boolean blocked, String reason, double probability) {
        static DetectionResult allow() { return new DetectionResult(false, "", 0.0); }
        static DetectionResult reject(String reason) {
            return new DetectionResult(true, reason, 0.0);
        }
    }
}

/** L2 语义分类器接口；本阶段仅 NoOp 占位，零真实调用、零费用。 */
interface InjectionMlClassifier {
    double injectionProbability(String input);
}

@Component
class NoOpInjectionMlClassifier implements InjectionMlClassifier {
    @Override public double injectionProbability(String input) { return 0.0; }
}
