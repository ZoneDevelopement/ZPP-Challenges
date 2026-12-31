package dev.nandi0813.zppchallenges.data;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Choices, wins and today's limits of one player. Main thread only. */
public final class PlayerData {

    private final UUID uuid;
    /** Active challenge ids in the order they were switched on, with their level. */
    private final Map<String, Integer> active = new LinkedHashMap<>();
    /** The level last chosen for a challenge, also while it is off. */
    private final Map<String, Integer> levels = new HashMap<>();
    private final Map<String, Integer> wins = new HashMap<>();
    private final Map<String, Integer> today = new HashMap<>();
    private int totalWins;
    private String day = "";

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
    }

    public PlayerData(UUID uuid, ConfigurationSection config) {
        this(uuid);
        read(config, "ACTIVE", active);
        read(config, "LEVELS", levels);
        read(config, "WINS", wins);
        read(config, "TODAY", today);
        totalWins = config.getInt("TOTAL-WINS");
        day = config.getString("DAY", "");
    }

    private static void read(ConfigurationSection config, String path, Map<String, Integer> into) {
        ConfigurationSection section = config.getConfigurationSection(path);
        if (section != null) for (String key : section.getKeys(false)) into.put(key, section.getInt(key));
    }

    public String toYaml() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("TOTAL-WINS", totalWins);
        config.set("DAY", day);
        config.createSection("ACTIVE", active);
        config.createSection("LEVELS", levels);
        config.createSection("WINS", wins);
        config.createSection("TODAY", today);
        return config.saveToString();
    }

    public UUID uuid() {
        return uuid;
    }

    public Map<String, Integer> active() {
        return active;
    }

    public int level(String id) {
        return active.getOrDefault(id, levels.getOrDefault(id, 1));
    }

    public void setLevel(String id, int level) {
        levels.put(id, level);
        active.computeIfPresent(id, (key, old) -> level);
    }

    public int wins(String id) {
        return wins.getOrDefault(id, 0);
    }

    public int totalWins() {
        return totalWins;
    }

    public void addTotalWin() {
        totalWins++;
    }

    public int addWin(String id) {
        return wins.merge(id, 1, Integer::sum);
    }

    /** How often this was counted today, for example "opponent-<uuid>" or "reward-<name>". */
    public int today(String key) {
        return LocalDate.now().toString().equals(day) ? today.getOrDefault(key, 0) : 0;
    }

    public void addToday(String key) {
        String now = LocalDate.now().toString();
        if (!now.equals(day)) {
            day = now;
            today.clear();
        }
        today.merge(key, 1, Integer::sum);
    }
}
