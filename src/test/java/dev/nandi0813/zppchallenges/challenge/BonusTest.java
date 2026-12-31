package dev.nandi0813.zppchallenges.challenge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class BonusTest {

    private static Challenge.Level level(int bonus, double elo) {
        return new Challenge.Level("", bonus, elo, List.of(), List.of());
    }

    @Test
    void bonusesAddUpToTheCap() {
        assertEquals(0, Bonus.total(List.of(), 200));
        assertEquals(90, Bonus.total(List.of(level(75, 0), level(15, 0)), 200));
        assertEquals(200, Bonus.total(List.of(level(150, 0), level(120, 0)), 200));
    }

    @Test
    void eloGrowsWithTheBonusUpToTheMaximum() {
        assertEquals(1, Bonus.eloMultiplier(List.of(), 200, 0.1, 1.2), 1e-9);
        assertEquals(1.05, Bonus.eloMultiplier(List.of(level(50, 0)), 200, 0.1, 1.2), 1e-9);
        assertEquals(1.1, Bonus.eloMultiplier(List.of(level(100, 0)), 200, 0.1, 1.2), 1e-9);
        assertEquals(1.2, Bonus.eloMultiplier(List.of(level(500, 0)), 1000, 0.1, 1.2), 1e-9);
    }

    @Test
    void aFixedMultiplierReplacesTheShareOfThatChallenge() {
        assertEquals(1.15, Bonus.eloMultiplier(List.of(level(100, 1.1), level(50, 0)), 200, 0.1, 1.2), 1e-9);
    }
}
