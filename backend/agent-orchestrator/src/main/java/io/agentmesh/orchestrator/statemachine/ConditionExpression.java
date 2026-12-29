package io.agentmesh.orchestrator.statemachine;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 画布条件表达式 → StateGraph 谓词（§13.1：只支持数值 / 字符串 / 布尔比较）。
 *
 * <p>原实现用 {@code split} 加「子串长度相减」反推运算符，遇到空白、多字符运算符或与
 * 字符串比较时容易静默返回 false。这里一次编译成不可变的比较对象，非法表达式在定义期就拒绝，
 * 不再把拼写错误伪装成「条件不成立」。
 */
public final class ConditionExpression {

    private static final Pattern COMPARISON = Pattern.compile(
            "^([A-Za-z0-9_.\\-]+)\\s*(>=|<=|==|!=|>|<)\\s*(.+)$");
    private static final Pattern FLAG = Pattern.compile("^(!?)([A-Za-z0-9_.\\-]+)$");

    private ConditionExpression() {}

    public static GraphModel.ConditionalEdge edge(
            GraphModel.NodeId from, GraphModel.NodeId to, String expression) {
        Predicate predicate = compile(expression);
        return new GraphModel.ConditionalEdge(from, ctx -> predicate.test(ctx.payload()), to);
    }

    /** 兼容既有调用与单元测试：每次调用即时编译，热路径请用 {@link #edge}。 */
    public static boolean evaluate(String expression, Map<String, Object> payload) {
        return compile(expression).test(payload);
    }

    static Predicate compile(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new IllegalArgumentException("condition expression required");
        }
        String text = expression.trim();
        Matcher comparison = COMPARISON.matcher(text);
        if (comparison.matches()) {
            return new Comparison(comparison.group(1), Operator.of(comparison.group(2)),
                    unquote(comparison.group(3)));
        }
        Matcher flag = FLAG.matcher(text);
        if (flag.matches()) {
            return new Flag(flag.group(2), flag.group(1).isEmpty());
        }
        throw new IllegalArgumentException("unsupported condition expression: " + expression);
    }

    private static String unquote(String value) {
        String trimmed = value.trim();
        if (trimmed.length() >= 2
                && ((trimmed.startsWith("'") && trimmed.endsWith("'"))
                || (trimmed.startsWith("\"") && trimmed.endsWith("\"")))) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    private enum Operator {
        GT(">"), LT("<"), GE(">="), LE("<="), EQ("=="), NE("!=");

        private final String symbol;
        Operator(String symbol) { this.symbol = symbol; }

        static Operator of(String symbol) {
            for (Operator op : values()) if (op.symbol.equals(symbol)) return op;
            throw new IllegalArgumentException("unsupported operator: " + symbol);
        }

        boolean apply(int comparison, boolean equality) {
            return switch (this) {
                case GT -> comparison > 0;
                case LT -> comparison < 0;
                case GE -> comparison >= 0;
                case LE -> comparison <= 0;
                case EQ -> equality;
                case NE -> !equality;
            };
        }
    }

    private interface Predicate {
        boolean test(Map<String, Object> payload);
    }

    private record Comparison(String key, Operator operator, String right) implements Predicate {
        @Override
        public boolean test(Map<String, Object> payload) {
            Object left = payload.get(key);
            if (left == null) {
                return operator == Operator.NE && !right.isBlank() && !"null".equals(right);
            }
            if (left instanceof Number number || isNumeric(right)) {
                Double a = asNumber(left);
                Double b = asNumber(right);
                if (a == null || b == null) {
                    // 一侧无法转成数字时退化为字符串比较，而不是静默判 false。
                    return operator.apply(String.valueOf(left).compareTo(right),
                            String.valueOf(left).equals(right));
                }
                return operator.apply(Double.compare(a, b), a.doubleValue() == b.doubleValue());
            }
            String a = String.valueOf(left);
            return operator.apply(a.compareTo(right), a.equals(right));
        }

        private static boolean isNumeric(String value) {
            if (value.isEmpty()) return false;
            try {
                Double.parseDouble(value);
                return true;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }

        private static Double asNumber(Object value) {
            if (value instanceof Number number) return number.doubleValue();
            try {
                return Double.parseDouble(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
    }

    private record Flag(String key, boolean expected) implements Predicate {
        @Override
        public boolean test(Map<String, Object> payload) {
            Object value = payload.get(key);
            boolean actual = value instanceof Boolean b ? b
                    : Boolean.parseBoolean(String.valueOf(value).toLowerCase(Locale.ROOT));
            return actual == expected;
        }
    }
}
