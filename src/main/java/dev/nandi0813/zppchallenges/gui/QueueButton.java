package dev.nandi0813.zppchallenges.gui;

import dev.nandi0813.api.Interface.QueueMenuButton;
import dev.nandi0813.zppchallenges.ZPPChallenges;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Opens the menu from the ranked and unranked queue menus, when challenges count in that queue. */
public record QueueButton(ZPPChallenges plugin, int getSlot) implements QueueMenuButton {

    public static final String ID = "zppchallenges";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public ItemStack getIcon(boolean ranked) {
        boolean counts = ranked ? plugin.settings().ranked() : plugin.settings().unranked();
        return counts ? plugin.guis().icon("QUEUE-BUTTON", Map.of()) : null;
    }

    @Override
    public void onClick(Player player, boolean ranked) {
        if (player.hasPermission("zppchallenges.use")) MainMenu.open(plugin, player);
        else plugin.messages().send(player, "NO-PERMISSION");
    }
}
