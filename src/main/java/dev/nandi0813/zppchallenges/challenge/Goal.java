package dev.nandi0813.zppchallenges.challenge;

import dev.nandi0813.zppchallenges.config.Params;
import java.util.function.Predicate;

/** Something to reach by winning, checked once when the match is decided. */
public record Goal(Predicate<Outcome> reached) {

    /**
     * How the match went for the player.
     * @param seconds fight time of all rounds
     * @param rounds rounds played, draws included
     * @param winsNeeded rounds needed to win the match
     * @param healthPercent health left after the last round
     * @param hitsTaken hits by other fighters
     */
    public record Outcome(int seconds, int rounds, int winsNeeded, double healthPercent, int hitsTaken) {}

    /** @throws IllegalArgumentException with a readable reason when the entry is wrong */
    public static Goal parse(Params params) {
        return switch (params.upper("TYPE", "")) {
            case "WIN_WITHIN" -> {
                int seconds = params.whole("SECONDS", 1, 7200);
                yield new Goal(outcome -> outcome.seconds() <= seconds);
            }
            // One round is always won without losing one, so it does not count.
            case "NO_ROUND_LOST" -> new Goal(outcome -> outcome.winsNeeded() > 1 && outcome.rounds() == outcome.winsNeeded());
            case "HEALTH_LEFT" -> {
                double percent = params.number("PERCENT", 1, 100);
                yield new Goal(outcome -> outcome.healthPercent() >= percent);
            }
            case "MAX_HITS_TAKEN" -> {
                int hits = params.whole("HITS", 0, 10000);
                yield new Goal(outcome -> outcome.hitsTaken() <= hits);
            }
            default -> throw new IllegalArgumentException("unknown goal type '" + params.upper("TYPE", "") + "'");
        };
    }
}
