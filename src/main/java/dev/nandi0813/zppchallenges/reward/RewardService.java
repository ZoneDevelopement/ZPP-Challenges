package dev.nandi0813.zppchallenges.reward;

import dev.nandi0813.api.Interface.Match;
import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.challenge.Bonus;
import dev.nandi0813.zppchallenges.challenge.Challenge;
import dev.nandi0813.zppchallenges.challenge.Selection.Active;
import dev.nandi0813.zppchallenges.config.Text;
import dev.nandi0813.zppchallenges.data.PlayerData;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** Gives the rewards of rewards.yml. Main thread only. */
public final class RewardService {

    /** Reward for a number of wins with one challenge. */
    public record Milestone(int wins, int xp, List<String> commands) {}

    private final ZPPChallenges plugin;
    private Map<String, Reward> rewards = Map.of();
    private TreeMap<Integer, Milestone> milestones = new TreeMap<>();

    public RewardService(ZPPChallenges plugin) {
        this.plugin = plugin;
    }

    public void load(ConfigurationSection config, Consumer<String> warn) {
        Map<String, Reward> loaded = new LinkedHashMap<>();
        ConfigurationSection root = config.getConfigurationSection("REWARDS");
        if (root != null) for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null || !section.getBoolean("ENABLED", true)) continue;
            String id = key.toLowerCase(Locale.ROOT);
            try {
                loaded.put(id, Reward.parse(id, section));
            } catch (IllegalArgumentException e) {
                warn.accept("Reward '" + key + "' skipped: " + e.getMessage());
            }
        }

        TreeMap<Integer, Milestone> steps = new TreeMap<>();
        ConfigurationSection stepRoot = config.getConfigurationSection("MILESTONES.WINS");
        if (stepRoot != null && config.getBoolean("MILESTONES.ENABLED")) for (String key : stepRoot.getKeys(false)) {
            try {
                int wins = Integer.parseInt(key);
                steps.put(wins, new Milestone(wins, stepRoot.getInt(key + ".XP"), stepRoot.getStringList(key + ".COMMANDS")));
            } catch (NumberFormatException e) {
                warn.accept("Milestone '" + key + "' skipped: it is not a number of wins");
            }
        }
        rewards = loaded;
        milestones = steps;
    }

    public Collection<Reward> all() {
        return rewards.values();
    }

    public Collection<Milestone> milestones() {
        return milestones.values();
    }

    /** The next milestone after this many wins, or null when all are done. */
    public Milestone next(int wins) {
        var entry = milestones.higherEntry(wins);
        return entry == null ? null : entry.getValue();
    }

    /** 1 when no elo reward applies. */
    public double eloMultiplier(Player player, Match match, List<Challenge.Level> levels) {
        int cap = plugin.settings().maxBonus();
        PlayerData data = plugin.store().get(player.getUniqueId());
        if (data == null || levels.isEmpty()) return 1;
        return rewards.values().stream()
                .filter(reward -> reward.type() == Reward.Type.ELO_MULTIPLIER && !reward.onlyWhenListed())
                .filter(reward -> allowed(reward, player, data, match, Bonus.total(levels, cap)))
                .mapToDouble(reward -> Bonus.eloMultiplier(levels, cap, reward.per100Bonus(), reward.max()))
                .max().orElse(1);
    }

    private static boolean allowed(Reward reward, Player player, PlayerData data, Match match, int bonus) {
        return reward.fits(bonus, match.isRanked(), String.valueOf(match.getLadderName()))
                && (reward.permission().isEmpty() || player.hasPermission(reward.permission()))
                && (reward.dailyMax() <= 0 || data.today(todayKey(reward)) < reward.dailyMax());
    }

    public static String todayKey(Reward reward) {
        return "reward-" + reward.id();
    }

    /** Gives everything a win earns and returns a summary line for each reward. */
    public List<String> give(Player player, PlayerData data, Match match, Player opponent, List<Active> paid, int bonus,
            int extraElo) {
        List<String> lines = new ArrayList<>();
        if (extraElo > 0) lines.add(plugin.messages().raw("SUMMARY.ELO", "amount", extraElo));

        String names = paid.stream().map(entry -> entry.challenge().name()).collect(Collectors.joining(", "));
        for (Reward reward : rewards.values()) {
            if (reward.onlyWhenListed()
                    && paid.stream().noneMatch(entry -> entry.challenge().rewards().contains(reward.id()))) continue;
            if (!allowed(reward, player, data, match, bonus)) continue;
            if (ThreadLocalRandom.current().nextDouble(100) >= reward.chance()) continue;

            Object[] values = {
                "player", player.getName(), "opponent", opponent == null ? "" : opponent.getName(),
                "bonus", bonus, "amount", reward.amount(bonus), "ladder", match.getLadderName(),
                "challenges", MiniMessage.miniMessage().stripTags(names)
            };
            String line = give(reward, player, match, bonus, values);
            if (line == null) continue;
            if (reward.dailyMax() > 0) data.addToday(todayKey(reward));
            if (!line.isEmpty()) lines.add(line);
        }

        data.addTotalWin();
        for (Active entry : paid) {
            Milestone milestone = milestones.get(data.addWin(entry.challenge().id()));
            if (milestone == null) continue;
            if (milestone.xp() > 0) ZonePracticeApi.getInstance().addExperience(player, milestone.xp());
            run(milestone.commands(), "player", player.getName(), "challenge", entry.challenge().id(),
                    "wins", milestone.wins());
            lines.add(plugin.messages().raw("SUMMARY.MILESTONE", "challenge", entry.challenge().name() + "<reset>",
                    "wins", milestone.wins(), "xp", milestone.xp()));
        }
        return lines;
    }

    /** Returns the summary line, empty for no line, or null when the reward gave nothing. */
    private String give(Reward reward, Player player, Match match, int bonus, Object[] values) {
        ZonePracticeApi api = ZonePracticeApi.getInstance();
        return switch (reward.type()) {
            case XP -> {
                int xp = reward.experience(match.getDurationSeconds(), bonus);
                if (xp <= 0) yield null;
                api.addExperience(player, xp);
                yield plugin.messages().raw("SUMMARY.XP", "amount", xp);
            }
            case EXTRA_MATCHES -> {
                // A negative number of matches left means unlimited.
                int ranked = api.getPlayerRankedLeft(player) < 0 ? 0 : reward.rankedMatches();
                int unranked = api.getPlayerUnRankedLeft(player) < 0 ? 0 : reward.unrankedMatches();
                if (ranked + unranked == 0) yield null;
                if (ranked > 0) api.addPlayerRanked(player, ranked);
                if (unranked > 0) api.addPlayerUnRanked(player, unranked);
                List<String> texts = new ArrayList<>();
                if (ranked > 0) texts.add(plugin.messages().raw("SUMMARY.EXTRA-RANKED", "amount", ranked));
                if (unranked > 0) texts.add(plugin.messages().raw("SUMMARY.EXTRA-UNRANKED", "amount", unranked));
                yield String.join("<newline>", texts);
            }
            case BROADCAST -> {
                Bukkit.broadcast(Text.mm(reward.message(), values));
                yield "";
            }
            case COMMAND -> {
                run(reward.commands(), values);
                yield plugin.messages().raw("SUMMARY.COMMAND", "name", reward.name());
            }
            // Already given with the elo of the match.
            case ELO_MULTIPLIER -> null;
        };
    }

    private static void run(List<String> commands, Object... values) {
        for (String command : commands) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), Text.fill(command, values));
    }
}
