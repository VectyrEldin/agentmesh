package io.agentmesh.orchestrator.mcp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 每轮计数隔离回归：旧单例计数器累计到 40 后会让整个进程永久拒绝该工具。 */
class ToolLimitsTurnTest {

    @Test
    void eachTurnHasItsOwnCounters() {
        ToolLimits limits = new ToolLimits(3, 10);
        for (int turn = 0; turn < 5; turn++) {
            ToolLimits.Turn current = limits.newTurn();
            for (int i = 0; i < 3; i++) current.check("placeholder.echo", i);
            assertEquals(3, current.used("placeholder.echo"));
            assertThrows(IllegalStateException.class,
                    () -> current.check("placeholder.echo", 3));
        }
    }

    @Test
    void turnsAreIndependent() {
        ToolLimits limits = new ToolLimits(2, 10);
        ToolLimits.Turn first = limits.newTurn();
        ToolLimits.Turn second = limits.newTurn();
        first.check("tool", 0);
        first.check("tool", 1);
        assertThrows(IllegalStateException.class, () -> first.check("tool", 2));
        second.check("tool", 0);
        assertEquals(1, second.used("tool"));
    }

    @Test
    void perTurnLimitAppliesInsideTurn() {
        ToolLimits.Turn turn = new ToolLimits(40, 2).newTurn();
        turn.check("tool", 0);
        assertThrows(IllegalStateException.class, () -> turn.check("tool", 2));
    }

    @Test
    void compatibilityCheckStartsFreshTurnOnZero() {
        ToolLimits limits = new ToolLimits(2, 10);
        for (int turn = 0; turn < 4; turn++) {
            limits.check("tool", 0);
            limits.check("tool", 1);
        }
        assertThrows(IllegalStateException.class, () -> limits.check("tool", 2));
    }

    @Test
    void invalidConfigurationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ToolLimits(0, 10));
    }
}
