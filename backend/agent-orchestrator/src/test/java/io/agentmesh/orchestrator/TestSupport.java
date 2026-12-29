// 占位骨架：JUnit 5 注解按原名出现、不写 import，由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator;

import java.util.Objects;

/** 纯 JDK 断言工具：让骨架规格在不依赖第三方测试库的前提下自洽可审阅。 */
public final class TestSupport {
    private TestSupport() {}

    public static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void eq(Object expected, Object actual, String message) {
        check(Objects.equals(expected, actual),
                message + " expected=" + expected + " actual=" + actual);
    }

    public static void expectThrows(Class<? extends Throwable> type,
                                    ThrowingRunnable body, String message) {
        try {
            body.run();
        } catch (Throwable t) {
            check(type.isInstance(t), message + " unexpected=" + t.getClass());
            return;
        }
        throw new AssertionError(message + " no exception thrown");
    }

    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Exception;
    }
}