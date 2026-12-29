package agentmesh.plugin.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 项目自定断言工具与测试载体契约：零第三方测试框架 import（D19 / 疑问 3 A 占位边界）。 */
public final class PluginTestSupport {
    private PluginTestSupport() {}

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("assertion failed: " + message);
        }
    }

    public static <T> void eq(T expected, T actual, String message) {
        check(Objects.equals(expected, actual),
                message + ": expected=" + expected + " actual=" + actual);
    }

    public static void expectThrows(Class<? extends Throwable> type, Runnable body, String message) {
        boolean thrown = false;
        try {
            body.run();
        } catch (Throwable t) {
            thrown = type.isInstance(t);
        }
        check(thrown, message + ": expected " + type.getSimpleName());
    }

    /** 项目自定用例接口；运行期绑定 ./gradlew test 由官方契约执行令收口（D19）。 */
    public interface TestCase {
        String name();
        void run();
    }

    /** 显式聚合，不依赖反射发现，保证零第三方坐标下可编译可执行。 */
    public static final class TestSuite {
        private final List<TestCase> cases = new ArrayList<>();
        private final List<String> passed = new ArrayList<>();

        public TestSuite add(TestCase testCase) {
            cases.add(testCase);
            return this;
        }

        public List<String> runAll() {
            for (TestCase c : cases) {
                c.run();
                passed.add(c.name());
            }
            return List.copyOf(passed);
        }

        public int caseCount() { return cases.size(); }
    }
}