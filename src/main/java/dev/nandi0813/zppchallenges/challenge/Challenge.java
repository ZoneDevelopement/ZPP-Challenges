package dev.nandi0813.zppchallenges.challenge;

import dev.nandi0813.zppchallenges.effect.Effect;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;

/**
 * One challenge from challenges.yml. Ladder names, conflicts and rewards are lowercase.
 * @param permission empty when everyone may use it
 * @param ladders empty when every ladder is allowed
 * @param rewards extra rewards only this challenge gives
 */
public record Challenge(
        String id,
        String name,
        Material icon,
        Category category,
        List<String> description,
        String permission,
        Set<String> ladders,
        Set<String> excludedLadders,
        Set<String> conflicts,
        Set<String> rewards,
        List<Level> levels) {

    /**
     * @param eloMultiplier fixed elo multiplier, 0 to use the share of the bonus
     */
    public record Level(String label, int bonus, double eloMultiplier, List<Effect> effects, List<Goal> goals) {}

    /** The level with this 1-based number; numbers outside the range are clamped after a config change. */
    public Level level(int number) {
        return levels.get(Math.clamp(number, 1, levels.size()) - 1);
    }

    public boolean allows(String ladder) {
        String name = ladder == null ? "" : ladder.toLowerCase(java.util.Locale.ROOT);
        return (ladders.isEmpty() || ladders.contains(name)) && !excludedLadders.contains(name);
    }

    public boolean conflictsWith(Challenge other) {
        return conflicts.contains(other.id) || other.conflicts.contains(id);
    }
}
