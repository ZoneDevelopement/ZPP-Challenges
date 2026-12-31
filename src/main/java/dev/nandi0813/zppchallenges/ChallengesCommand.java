package dev.nandi0813.zppchallenges;

import dev.nandi0813.zppchallenges.gui.MainMenu;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;

final class ChallengesCommand implements TabExecutor {

    private static final String ADMIN = "zppchallenges.admin";

    private final ZPPChallenges plugin;

    ChallengesCommand(ZPPChallenges plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload") && sender.hasPermission(ADMIN)) {
            try {
                plugin.loadConfigs();
                plugin.messages().send(sender, "RELOADED", "count", plugin.challenges().all().size());
            } catch (InvalidConfigurationException e) {
                // The old settings stay in use.
                plugin.getLogger().warning("Reload failed: " + e.getMessage());
                plugin.messages().send(sender, "RELOAD-FAILED");
            }
        } else if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "PLAYERS-ONLY");
        } else if (!player.hasPermission("zppchallenges.use")) {
            plugin.messages().send(player, "NO-PERMISSION");
        } else {
            MainMenu.open(plugin, player);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return args.length == 1 && sender.hasPermission(ADMIN) && "reload".startsWith(args[0].toLowerCase(java.util.Locale.ROOT))
                ? List.of("reload") : List.of();
    }
}
