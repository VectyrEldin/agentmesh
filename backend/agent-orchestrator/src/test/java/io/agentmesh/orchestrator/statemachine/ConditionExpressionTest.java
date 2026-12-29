package io.agentmesh.orchestrator.statemachine;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.agentmesh.orchestrator.statemachine.ConditionExpression.evaluate;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 条件表达式回归：旧实现的运算符反推与字符串 >=/<= 静默判 false。 */
class ConditionExpressionTest {

    private static Map<String, Object> payload() {
        return Map.of("amount", 42, "tier", "gold", "flag", true, "ratio", 0.5);
    }

    @Test
    void numericOperators() {
        Map<String, Object> p = payload();
        assertTrue(evaluate("amount > 10", p));
        assertTrue(evaluate("amount>=42", p));
        assertTrue(evaluate("amount <= 42", p));
        assertTrue(evaluate("amount == 42", p));
        assertTrue(evaluate(" amount != 41 ", p));
        assertFalse(evaluate("amount < 10", p));
        assertTrue(evaluate("ratio >= 0.5", p));
    }

    @Test
    void stringOperatorsIncludeInclusiveComparisons() {
        Map<String, Object> p = payload();
        assertTrue(evaluate("tier == 'gold'", p));
        assertTrue(evaluate("tier != silver", p));
        assertTrue(evaluate("tier >= 'aaa'", p));
        assertTrue(evaluate("tier <= 'z'", p));
        assertTrue(evaluate("tier > 'a'", p));
        assertFalse(evaluate("tier < 'a'", p));
    }

    @Test
    void booleanFlagsAndNegation() {
        Map<String, Object> p = payload();
        assertTrue(evaluate("flag", p));
        assertFalse(evaluate("!flag", p));
        assertTrue(evaluate("!missing", p));
    }

    @Test
    void nullLeftOperandIsHandled() {
        assertFalse(evaluate("missing == 1", Map.of()));
        assertTrue(evaluate("missing != 1", Map.of()));
    }

    @Test
    void malformedExpressionsFailFast() {
        assertThrows(IllegalArgumentException.class, () -> evaluate("", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> evaluate("amount ~~ 1", Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate("amount >", Map.of()));
    }

    @Test
    void compiledEdgeEvaluatesAgainstContext() {
        GraphModel.WorkflowContext ctx = new GraphModel.WorkflowContext(
                java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), java.util.UUID.randomUUID(),
                0, 0, payload(), java.util.List.of());
        GraphModel.ConditionalEdge edge = ConditionExpression.edge(
                new GraphModel.NodeId("a"), new GraphModel.NodeId("b"), "amount >= 42");
        assertTrue(edge.condition().test(ctx));
    }
}
