package dev.nandi0813.zppchallenges;

import dev.nandi0813.zppchallenges.challenge.Selection.Active;
import dev.nandi0813.zppchallenges.data.PlayerData;
import java.util.List;
import java.util.stream.Collectors;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/** %zppchallenges_active%, _active_count, _bonus, _wins and _wins_<challenge>. */
final class ChallengesExpansion extends PlaceholderExpansion {

    private final ZPPChallenges plugin;

    ChallengesExpansion(ZPPChallenges plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "zppchallenges";
    }

    @Override
    public String getAuthor() {
        return "Nandi0813";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offline, String params) {
        Player player = offline == null ? null : offline.getPlayer();
        PlayerData data = player == null ? null : plugin.store().get(player.getUniqueId());
        if (data == null) return "";
        if (params.startsWith("wins_")) return String.valueOf(data.wins(params.substring(5)));
        if (params.equals("wins")) return String.valueOf(data.totalWins());

        List<Active> active = plugin.selection().active(player, data);
        return switch (params) {
            case "active" -> active.stream()
                    .map(entry -> MiniMessage.miniMessage().stripTags(entry.challenge().name()))
                    .collect(Collectors.joining(", "));
            case "active_count" -> String.valueOf(active.size());
            case "bonus" -> String.valueOf(plugin.selection().bonus(active));
            default -> null;
        };
    }
}
