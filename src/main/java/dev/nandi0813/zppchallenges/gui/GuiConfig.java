package dev.nandi0813.zppchallenges.gui;

import dev.nandi0813.zppchallenges.config.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/** guis.yml: every icon, slot, text and sound of the menus. */
public record GuiConfig(ConfigurationSection config) {

    public String text(String path) {
        return config.getString(path, path);
    }

    public int slot(String path) {
        return config.getInt(path + ".SLOT", -1);
    }

    public List<Integer> slots(String path) {
        return config.getIntegerList(path);
    }

    public Component title(String path, Object... pairs) {
        return Text.mm(Text.fill(text(path + ".TITLE"), pairs));
    }

    /** The icon under this path. */
    public ItemStack icon(String path, Map<String, List<String>> blocks, Object... pairs) {
        Material material = Material.matchMaterial(text(path + ".MATERIAL"));
        return icon(material == null || !material.isItem() ? Material.BARRIER : material, path, blocks, pairs);
    }

    /**
     * An icon with the name and lore under this path.
     * @param blocks lore lines that are only "%key%" and become several lines, or none
     */
    public ItemStack icon(Material material, String path, Map<String, List<String>> blocks, Object... pairs) {
        ItemStack item = ItemStack.of(material);
        List<Component> lore = new ArrayList<>();
        for (String line : config.getStringList(path + ".LORE")) {
            List<String> block = line.startsWith("%") && line.endsWith("%") && line.length() > 2
                    ? blocks.get(line.substring(1, line.length() - 1)) : null;
            for (String text : block == null ? List.of(line) : block) lore.add(Text.item(Text.fill(text, pairs)));
        }
        item.editMeta(meta -> {
            meta.displayName(Text.item(Text.fill(text(path + ".NAME"), pairs)));
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.values());
        });
        return item;
    }

    public static ItemStack glowing(ItemStack item, boolean glow) {
        if (glow) item.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return item;
    }

    public static ItemStack head(ItemStack item, Player owner) {
        item.editMeta(SkullMeta.class, meta -> meta.setPlayerProfile(owner.getPlayerProfile()));
        return item;
    }

    public void sound(Player player, String key) {
        String sound = config.getString("SOUNDS." + key + ".SOUND", "");
        if (!sound.isEmpty()) player.playSound(player.getLocation(), sound,
                (float) config.getDouble("SOUNDS." + key + ".VOLUME", 1), (float) config.getDouble("SOUNDS." + key + ".PITCH", 1));
    }
}
