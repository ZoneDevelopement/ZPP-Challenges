package dev.nandi0813.zppchallenges.challenge;

import dev.nandi0813.zppchallenges.config.Params;
import dev.nandi0813.zppchallenges.effect.Effect;
import dev.nandi0813.zppchallenges.effect.Effects;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/** The challenges of challenges.yml. A wrong entry is skipped and reported, the rest still loads. */
public final class ChallengeManager {

    private final Map<String, Challenge> challenges = new LinkedHashMap<>();

    public ChallengeManager(ConfigurationSection config, Consumer<String> warn) {
        ConfigurationSection root = config.getConfigurationSection("CHALLENGES");
        if (root == null) return;

        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            String id = key.toLowerCase(Locale.ROOT);
            if (section == null) {
                warn.accept("Challenge '" + key + "' skipped: it has no settings");
                continue;
            }
            if (!section.getBoolean("ENABLED", true)) continue;
            try {
                challenges.put(id, parse(id, section));
            } catch (IllegalArgumentException e) {
                warn.accept("Challenge '" + key + "' skipped: " + e.getMessage());
            }
        }
    }

    private static Challenge parse(String id, ConfigurationSection section) {
        Material icon = Material.matchMaterial(section.getString("ICON", ""));
        if (icon == null || icon.isAir()) throw new IllegalArgumentException("ICON is not an item");

        Category category;
        try {
            category = Category.valueOf(section.getString("CATEGORY", "CUSTOM").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown CATEGORY '" + section.getString("CATEGORY") + "'");
        }

        List<Challenge.Level> levels = new ArrayList<>();
        ConfigurationSection levelRoot = section.getConfigurationSection("LEVELS");
        if (levelRoot == null) levels.add(level(section));
        else for (String number : levelRoot.getKeys(false)) {
            ConfigurationSection level = levelRoot.getConfigurationSection(number);
            if (level == null) throw new IllegalArgumentException("level " + number + " has no settings");
            levels.add(level(level));
        }
        if (levels.isEmpty()) throw new IllegalArgumentException("LEVELS is empty");

        return new Challenge(id, section.getString("NAME", id), icon, category,
                List.copyOf(section.getStringList("DESCRIPTION")), section.getString("PERMISSION", ""),
                lower(section, "LADDERS"), lower(section, "EXCLUDED-LADDERS"), lower(section, "CONFLICTS"),
                lower(section, "REWARDS"), List.copyOf(levels));
    }

    private static Challenge.Level level(ConfigurationSection section) {
        int bonus = section.getInt("BONUS", -1);
        if (bonus < 0) throw new IllegalArgumentException("BONUS must be 0 or more");
        double elo = section.getDouble("ELO-MULTIPLIER", 0);
        if (elo != 0 && elo < 1) throw new IllegalArgumentException("ELO-MULTIPLIER must be 1 or more");

        List<Effect> effects = parts(section, "EFFECTS", Effects::parse);
        List<Goal> goals = parts(section, "GOALS", Goal::parse);
        if (effects.isEmpty() && goals.isEmpty()) throw new IllegalArgumentException("it needs EFFECTS or GOALS");
        return new Challenge.Level(section.getString("LABEL", ""), bonus, elo, effects, goals);
    }

    private static <T> List<T> parts(ConfigurationSection section, String key, Function<Params, T> parser) {
        return section.getMapList(key).stream().map(map -> parser.apply(new Params(map))).toList();
    }

    private static Set<String> lower(ConfigurationSection section, String key) {
        return section.getStringList(key).stream()
                .map(entry -> entry.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public Challenge get(String id) {
        return challenges.get(id);
    }

    public Collection<Challenge> all() {
        return challenges.values();
    }

    public List<Challenge> in(Category category) {
        return challenges.values().stream().filter(challenge -> challenge.category() == category).toList();
    }

    /** Names in rewards that no reward has, for a warning on load. */
    public Set<String> unknownRewards(Set<String> known) {
        Set<String> unknown = new HashSet<>();
        for (Challenge challenge : challenges.values()) unknown.addAll(challenge.rewards());
        unknown.removeAll(known);
        return unknown;
    }
}
