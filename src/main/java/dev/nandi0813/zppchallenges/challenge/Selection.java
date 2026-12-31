package dev.nandi0813.zppchallenges.challenge;

import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.data.PlayerData;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;

/** What a player has switched on, and whether they may change it. */
public final class Selection {

    /** One switched on challenge with its level. */
    public record Active(Challenge challenge, int number) {
        public Challenge.Level level() {
            return challenge.level(number);
        }
    }

    private final ZPPChallenges plugin;

    public Selection(ZPPChallenges plugin) {
        this.plugin = plugin;
    }

    /** The usable choices. Challenges that were removed, or that the player may no longer use, are left out. */
    public List<Active> active(Player player, PlayerData data) {
        List<Active> result = new ArrayList<>();
        data.active().forEach((id, level) -> {
            Challenge challenge = plugin.challenges().get(id);
            if (challenge == null || !permitted(player, challenge) || result.size() >= plugin.settings().maxActive()) return;
            if (result.stream().anyMatch(other -> other.challenge().conflictsWith(challenge))) return;
            result.add(new Active(challenge, Math.clamp(level, 1, challenge.levels().size())));
        });
        return result;
    }

    public int bonus(List<Active> active) {
        return Bonus.total(active.stream().map(Active::level).toList(), plugin.settings().maxBonus());
    }

    public static boolean permitted(Player player, Challenge challenge) {
        return challenge.permission().isEmpty() || player.hasPermission(challenge.permission());
    }

    public static boolean inMatch(Player player) {
        return ZonePracticeApi.getInstance().getMatch(player) != null;
    }

    /** Why the challenge cannot be switched on, as MiniMessage, or null when it can. */
    public String denial(Player player, PlayerData data, Challenge challenge) {
        if (inMatch(player)) return plugin.messages().raw("DENIED.IN-MATCH");
        if (!permitted(player, challenge)) return plugin.messages().raw("DENIED.PERMISSION");
        List<Active> active = active(player, data);
        for (Active other : active)
            if (other.challenge().conflictsWith(challenge))
                return plugin.messages().raw("DENIED.CONFLICT", "other", other.challenge().name());
        if (active.size() >= plugin.settings().maxActive())
            return plugin.messages().raw("DENIED.MAX-ACTIVE", "max", plugin.settings().maxActive());
        return null;
    }

    public void turnOn(Player player, PlayerData data, Challenge challenge) {
        // Leftovers of removed challenges would take up the free places.
        List<String> usable = active(player, data).stream().map(entry -> entry.challenge().id()).toList();
        data.active().keySet().retainAll(usable);
        data.active().put(challenge.id(), Math.clamp(data.level(challenge.id()), 1, challenge.levels().size()));
        plugin.store().save(data);
    }

    public void turnOff(PlayerData data, Challenge challenge) {
        data.active().remove(challenge.id());
        plugin.store().save(data);
    }

    public void clear(PlayerData data) {
        data.active().clear();
        plugin.store().save(data);
    }

    public void nextLevel(PlayerData data, Challenge challenge) {
        int level = Math.clamp(data.level(challenge.id()), 1, challenge.levels().size());
        data.setLevel(challenge.id(), level % challenge.levels().size() + 1);
        plugin.store().save(data);
    }
}
