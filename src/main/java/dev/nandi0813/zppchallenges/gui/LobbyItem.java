package dev.nandi0813.zppchallenges.gui;

import dev.nandi0813.api.Enum.HotbarLayout;
import dev.nandi0813.api.Interface.HotbarItem;
import dev.nandi0813.zppchallenges.ZPPChallenges;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Opens the menu from the lobby hotbar. */
public record LobbyItem(ZPPChallenges plugin, int getSlot) implements HotbarItem {

    public static final String ID = "zppchallenges";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public HotbarLayout getLayout() {
        return HotbarLayout.LOBBY;
    }

    @Override
    public ItemStack getItem(Player player) {
        return player.hasPermission("zppchallenges.use") ? plugin.guis().icon("LOBBY-ITEM", Map.of()) : null;
    }

    @Override
    public void onUse(Player player) {
        MainMenu.open(plugin, player);
    }
}
