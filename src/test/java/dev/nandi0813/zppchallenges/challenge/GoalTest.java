package dev.nandi0813.zppchallenges.challenge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.nandi0813.zppchallenges.config.Params;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GoalTest {

    private static boolean reached(Map<String, Object> goal, Goal.Outcome outcome) {
        return Goal.parse(new Params(goal)).reached().test(outcome);
    }

    @Test
    void limitsAreInclusive() {
        Goal.Outcome outcome = new Goal.Outcome(45, 1, 1, 50, 15);
        assertEquals(true, reached(Map.of("TYPE", "WIN_WITHIN", "SECONDS", 45), outcome));
        assertEquals(false, reached(Map.of("TYPE", "WIN_WITHIN", "SECONDS", 44), outcome));
        assertEquals(true, reached(Map.of("TYPE", "HEALTH_LEFT", "PERCENT", 50), outcome));
        assertEquals(false, reached(Map.of("TYPE", "HEALTH_LEFT", "PERCENT", 51), outcome));
        assertEquals(true, reached(Map.of("TYPE", "MAX_HITS_TAKEN", "HITS", 15), outcome));
        assertEquals(false, reached(Map.of("TYPE", "MAX_HITS_TAKEN", "HITS", 14), outcome));
    }

    @Test
    void flawlessNeedsSeveralRoundsAndNoLostOne() {
        Map<String, Object> goal = Map.of("TYPE", "NO_ROUND_LOST");
        assertEquals(false, reached(goal, new Goal.Outcome(30, 1, 1, 100, 0)));
        assertEquals(true, reached(goal, new Goal.Outcome(30, 2, 2, 100, 0)));
        assertEquals(false, reached(goal, new Goal.Outcome(30, 3, 2, 100, 0)));
    }

    @Test
    void wrongEntriesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Goal.parse(new Params(Map.of("TYPE", "NOPE"))));
        assertThrows(IllegalArgumentException.class, () -> Goal.parse(new Params(Map.of("TYPE", "WIN_WITHIN"))));
        assertThrows(IllegalArgumentException.class,
                () -> Goal.parse(new Params(Map.of("TYPE", "WIN_WITHIN", "SECONDS", -5))));
    }
}
