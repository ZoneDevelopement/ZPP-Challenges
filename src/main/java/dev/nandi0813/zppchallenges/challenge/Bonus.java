package dev.nandi0813.zppchallenges.challenge;

import java.util.Collection;

/** The bonus maths, in percent. */
public final class Bonus {

    private Bonus() {}

    public static int total(Collection<Challenge.Level> levels, int cap) {
        long sum = levels.stream().mapToLong(Challenge.Level::bonus).sum();
        return (int) Math.min(sum, cap);
    }

    /**
     * Each level adds its fixed multiplier, or its share of the bonus.
     * @param per100 what a +100% bonus adds, 0.1 for 1.1x
     * @param max the highest multiplier
     */
    public static double eloMultiplier(Collection<Challenge.Level> levels, int cap, double per100, double max) {
        double fixed = 0;
        long shared = 0;
        for (Challenge.Level level : levels) {
            if (level.eloMultiplier() > 0) fixed += level.eloMultiplier() - 1;
            else shared += level.bonus();
        }
        return Math.clamp(1 + fixed + Math.min(shared, cap) / 100.0 * per100, 1, Math.max(1, max));
    }
}
