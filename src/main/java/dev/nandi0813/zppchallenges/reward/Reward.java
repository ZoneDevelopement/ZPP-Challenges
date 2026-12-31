package dev.nandi0813.zppchallenges.reward;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.configuration.ConfigurationSection;

/** One reward from rewards.yml with its conditions. */
public record Reward(
        String id,
        Type type,
        String name,
        double amount,
        boolean scale,
        double max,
        double matchXpPercent,
        int rankedMatches,
        int unrankedMatches,
        double per100Bonus,
        String message,
        List<String> commands,
        int minBonus,
        double chance,
        Matches matches,
        Set<String> ladders,
        String permission,
        int dailyMax,
        boolean onlyWhenListed) {

    public enum Type {
        XP,
        ELO_MULTIPLIER,
        EXTRA_MATCHES,
        BROADCAST,
        COMMAND
    }

    public enum Matches {
        ANY,
        RANKED,
        UNRANKED
    }

    /** @throws IllegalArgumentException with a readable reason when the entry is wrong */
    static Reward parse(String id, ConfigurationSection section) {
        Type type = choice(Type.class, section.getString("TYPE", ""), "TYPE");
        Reward reward = new Reward(id, type, section.getString("NAME", id), section.getDouble("AMOUNT"),
                section.getBoolean("SCALE"), section.getDouble("MAX"), section.getDouble("MATCH-XP-PERCENT"),
                section.getInt("RANKED"), section.getInt("UNRANKED"), section.getDouble("PER-100-BONUS"),
                section.getString("MESSAGE", ""), List.copyOf(section.getStringList("COMMANDS")),
                section.getInt("MIN-BONUS"), section.getDouble("CHANCE", 100),
                choice(Matches.class, section.getString("MATCHES", "ANY"), "MATCHES"),
                section.getStringList("LADDERS").stream()
                        .map(name -> name.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet()),
                section.getString("PERMISSION", ""), section.getInt("DAILY-MAX"),
                section.getBoolean("ONLY-WHEN-LISTED"));
        if (type == Type.COMMAND && reward.commands.isEmpty()) throw new IllegalArgumentException("COMMANDS is empty");
        if (type == Type.BROADCAST && reward.message.isEmpty()) throw new IllegalArgumentException("MESSAGE is empty");
        if (type == Type.ELO_MULTIPLIER && reward.max < 1) throw new IllegalArgumentException("MAX must be 1 or more");
        if (reward.amount < 0 || reward.rankedMatches < 0 || reward.unrankedMatches < 0 || reward.per100Bonus < 0)
            throw new IllegalArgumentException("amounts cannot be negative");
        return reward;
    }

    private static <E extends Enum<E>> E choice(Class<E> type, String value, String key) {
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown " + key + " '" + value + "'");
        }
    }

    /** AMOUNT, raised by the bonus when SCALE is on, up to MAX. */
    public int amount(int bonus) {
        return capped(scale ? amount * (100 + bonus) / 100 : amount);
    }

    /** Extra experience: the bonus share of what the match itself gave, plus the amount. */
    public int experience(int matchXp, int bonus) {
        return capped(matchXp * (bonus / 100.0) * (matchXpPercent / 100) + (scale ? amount * (100 + bonus) / 100 : amount));
    }

    private int capped(double value) {
        return (int) Math.round(max > 0 ? Math.min(value, max) : value);
    }

    /** The conditions that do not depend on the player. */
    public boolean fits(int bonus, boolean ranked, String ladder) {
        return bonus >= minBonus
                && (matches == Matches.ANY || (matches == Matches.RANKED) == ranked)
                && (ladders.isEmpty() || ladders.contains(ladder.toLowerCase(Locale.ROOT)));
    }
}
