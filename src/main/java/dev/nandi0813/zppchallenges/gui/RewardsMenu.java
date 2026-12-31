package dev.nandi0813.zppchallenges.gui;

import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.challenge.Bonus;
import dev.nandi0813.zppchallenges.challenge.Selection.Active;
import dev.nandi0813.zppchallenges.config.Text;
import dev.nandi0813.zppchallenges.data.PlayerData;
import dev.nandi0813.zppchallenges.reward.Reward;
import dev.nandi0813.zppchallenges.reward.RewardService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;

/** What a win gives with the challenges that are on now. */
final class RewardsMenu extends Menu {

    private static final int EXAMPLE_SECONDS = 60;

    RewardsMenu(ZPPChallenges plugin, Player viewer, PlayerData data) {
        super(plugin, viewer, data, 6, plugin.guis().title("REWARDS"));
    }

    @Override
    protected void draw() {
        List<Active> active = plugin.selection().active(viewer, data);
        int bonus = plugin.selection().bonus(active);
        button("REWARDS.HEADER", null, "bonus", bonus, "active", active.size());

        List<Reward> shown = plugin.rewards().all().stream()
                .filter(reward -> !reward.onlyWhenListed()
                        || active.stream().anyMatch(entry -> entry.challenge().rewards().contains(reward.id())))
                .limit(Layout.PAGE).toList();
        List<Integer> slots = Layout.slots(shown.size(), 2, 3);
        for (int i = 0; i < shown.size(); i++) reward(slots.get(i), shown.get(i), active, bonus);

        if (!plugin.rewards().milestones().isEmpty()) {
            List<String> steps = plugin.rewards().milestones().stream()
                    .map(step -> Text.fill(gui().text("REWARDS.MILESTONE"), "wins", step.wins(), "xp", step.xp())).toList();
            set(gui().slot("REWARDS.MILESTONES"), gui().icon("REWARDS.MILESTONES", Map.of("milestones", steps)), null);
        }
        backButton();
        closeButton();
    }

    private void reward(int slot, Reward reward, List<Active> active, int bonus) {
        boolean ready = bonus > 0 && bonus >= reward.minBonus();
        List<String> conditions = new ArrayList<>();
        if (reward.minBonus() > 0) conditions.add(Text.fill(gui().text("REWARDS.CONDITIONS.MIN-BONUS"), "bonus", reward.minBonus()));
        if (reward.chance() < 100) conditions.add(Text.fill(gui().text("REWARDS.CONDITIONS.CHANCE"), "chance", reward.chance()));
        if (reward.matches() != Reward.Matches.ANY) conditions.add(gui().text("REWARDS.CONDITIONS." + reward.matches()));
        if (reward.dailyMax() > 0) conditions.add(Text.fill(gui().text("REWARDS.CONDITIONS.TODAY"),
                "today", data.today(RewardService.todayKey(reward)), "max", reward.dailyMax()));

        List<String> matches = new ArrayList<>();
        if (reward.rankedMatches() > 0) matches.add(Text.fill(gui().text("REWARDS.EXTRA-RANKED"), "amount", reward.rankedMatches()));
        if (reward.unrankedMatches() > 0) matches.add(Text.fill(gui().text("REWARDS.EXTRA-UNRANKED"), "amount", reward.unrankedMatches()));

        double elo = Bonus.eloMultiplier(active.stream().map(Active::level).toList(),
                plugin.settings().maxBonus(), reward.per100Bonus(), reward.max());
        set(slot, GuiConfig.glowing(gui().icon("REWARDS.TYPES." + reward.type(),
                Map.of("conditions", conditions, "matches", matches, "state", List.of(gui().text(ready ? "REWARDS.READY" : "REWARDS.NOT-READY"))),
                "name", reward.name(), "bonus", bonus, "xp", reward.experience(EXAMPLE_SECONDS, bonus),
                "amount", reward.amount(bonus), "multiplier", String.format(java.util.Locale.ROOT, "%.2f", elo)), ready), null);
    }
}
