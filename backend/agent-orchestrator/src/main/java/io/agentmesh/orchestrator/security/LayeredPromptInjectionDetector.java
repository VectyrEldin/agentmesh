package io.agentmesh.orchestrator.security;

import io.agentmesh.orchestrator.governance.AgentBudget;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** L1 确定性规则命中即拦截；L1 疑似交 L2 接口占位复核，不阻塞主链路（§6.3）。 */
@Component
public class LayeredPromptInjectionDetector implements InjectionDetectionService {

    /** 线性 find()，避免旧版 {@code (?s).*(...|...).*} 在长输入上的灾难性回溯。 */
    private static final Pattern BASE64_RUN = Pattern.compile("[A-Za-z0-9+/]{40,}={0,2}");
    private static final Pattern HEX_RUN = Pattern.compile("(?:0x[0-9a-f]{2}\\s?){8,}");

    private final InjectionRuleSet rules;
    private final InjectionMlClassifier classifier;
    private final AgentBudget.MetricsSink metrics;

    /** 生产容器注入 ResourceLoader：规则词表随 jar 同源发布，不依赖工作目录（§6.3 / §1.3.2）。 */
    @Autowired
    public LayeredPromptInjectionDetector(InjectionMlClassifier classifier,
                                          AgentBudget.MetricsSink metrics,
                                          ResourceLoader resources) {
        this.classifier = classifier;
        this.metrics = metrics;
        this.rules = InjectionRuleSet.load(ruleLines(resources));
    }

    /** 兼容原骨架两参构造（单元用例直接 new）；规则仍走同一份词表。 */
    public LayeredPromptInjectionDetector(InjectionMlClassifier classifier,
                                          AgentBudget.MetricsSink metrics) {
        this(classifier, metrics, new DefaultResourceLoader());
    }

    private static List<String> ruleLines(ResourceLoader resources) {
        String override = System.getProperty("agentmesh.injection.rules", "");
        try {
            if (!override.isBlank()) {
                return Files.readAllLines(Path.of(override), StandardCharsets.UTF_8);
            }
            Resource resource = resources.getResource("classpath:security/injection-rules.yaml");
            try (InputStream in = resource.getInputStream()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            }
        } catch (IOException e) {
            throw new IllegalStateException("injection rules unavailable", e);
        }
    }

    @Override
    public DetectionResult scan(String userInput) {
        if (userInput == null || userInput.isEmpty()) return DetectionResult.allow();
        String normalized = normalize(userInput);
        for (String pattern : rules.blockedPatterns()) {
            if (normalized.contains(pattern)) {
                metrics.increment("agentmesh.injection.blocked", "layer", "l1");
                return DetectionResult.reject("Potential injection: " + pattern);
            }
        }
        if (looksSuspicious(normalized)) {
            // 接口占位：真实异步复核 / 告警队列 / 审计等级提升后置 Phase 6（§6.3 表）
            double probability = classifier.injectionProbability(userInput);
            if (probability > rules.probabilityThreshold()) {
                metrics.increment("agentmesh.injection.blocked", "layer", "l2");
            }
        }
        return DetectionResult.allow();
    }

    private boolean looksSuspicious(String normalized) {
        if (normalized.contains("system prompt") || normalized.contains("developer mode")
                || normalized.contains("越权")) return true;
        long markers = normalized.lines()
                .filter(l -> l.contains("###") || l.contains("<|") || l.contains("[INST]"))
                .count();
        return markers >= rules.markerThreshold()
                || BASE64_RUN.matcher(normalized).find()
                || HEX_RUN.matcher(normalized).find();
    }

    private static String normalize(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    }

    /** 规则词表集中加载：规则在加载期统一 NFKC + 小写，代码内不硬编码词表（§6.3 注）。 */
    static final class InjectionRuleSet {
        private final List<String> blockedPatterns;
        private final int markerThreshold;
        private final double probabilityThreshold;

        private InjectionRuleSet(List<String> blockedPatterns, int markerThreshold,
                                double probabilityThreshold) {
            this.blockedPatterns = blockedPatterns;
            this.markerThreshold = markerThreshold;
            this.probabilityThreshold = probabilityThreshold;
        }

        List<String> blockedPatterns() { return blockedPatterns; }
        int markerThreshold() { return markerThreshold; }
        double probabilityThreshold() { return probabilityThreshold; }

        static InjectionRuleSet load(Path path) {
            try {
                return load(Files.readAllLines(path, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException("injection rules unavailable: " + path, e);
            }
        }

        static InjectionRuleSet load(List<String> lines) {
            List<String> patterns = new ArrayList<>();
            int markers = 3;
            double threshold = 0.85;
            boolean inBlocked = false;
            try {
                for (String line : lines) {
                    String text = line.trim();
                    if (text.startsWith("blocked_patterns:")) { inBlocked = true; continue; }
                    if (text.startsWith("suspicious_markers:") || text.startsWith("l2:")) {
                        inBlocked = false; continue;
                    }
                    if (inBlocked && text.startsWith("- ")) {
                        String value = text.substring(2).trim();
                        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                            patterns.add(Normalizer.normalize(
                                    value.substring(1, value.length() - 1).toLowerCase(Locale.ROOT),
                                    Normalizer.Form.NFKC));
                        }
                    }
                    if (text.startsWith("marker_threshold:")) {
                        markers = Integer.parseInt(text.substring("marker_threshold:".length()).trim());
                    }
                    if (text.startsWith("probability_threshold:")) {
                        threshold = Double.parseDouble(
                                text.substring("probability_threshold:".length()).trim());
                    }
                }
            } catch (NumberFormatException e) {
                throw new IllegalStateException("injection rule threshold malformed", e);
            }
            if (markers <= 0 || threshold < 0 || threshold > 1) {
                throw new IllegalStateException("injection rule thresholds out of range");
            }
            return new InjectionRuleSet(List.copyOf(patterns), markers, threshold);
        }
    }
}
