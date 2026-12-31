package dev.nandi0813.zppchallenges.effect;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Item groups for the config and small inventory helpers. */
public final class Items {

    private Items() {}

    /** A group name such as SWORDS, or a material name. */
    public static Predicate<Material> matcher(List<String> names) {
        List<Predicate<Material>> matchers = names.stream().map(Items::matcher).toList();
        return material -> matchers.stream().anyMatch(matcher -> matcher.test(material));
    }

    private static Predicate<Material> matcher(String name) {
        return switch (name) {
            case "SWORDS" -> material -> material.name().endsWith("_SWORD");
            case "AXES" -> material -> material.name().endsWith("_AXE");
            case "SPEARS" -> material -> material.name().endsWith("_SPEAR");
            case "BOWS" -> material -> material == Material.BOW || material == Material.CROSSBOW;
            case "GOLDEN_APPLES" -> material ->
                    material == Material.GOLDEN_APPLE || material == Material.ENCHANTED_GOLDEN_APPLE;
            case "POTIONS" -> material -> material == Material.POTION
                    || material == Material.SPLASH_POTION
                    || material == Material.LINGERING_POTION;
            default -> {
                Material exact = Material.getMaterial(name);
                if (exact == null) throw new IllegalArgumentException("unknown item '" + name + "'");
                yield material -> material == exact;
            }
        };
    }

    public static boolean isWeapon(Material material) {
        String name = material.name();
        return name.endsWith("_SWORD") || name.endsWith("_AXE") || name.endsWith("_SPEAR")
                || material == Material.MACE || material == Material.TRIDENT;
    }

    public static boolean isArmor(Material material) {
        String name = material.name();
        return name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS");
    }

    public static boolean isEmpty(ItemStack item) {
        return item == null || item.isEmpty();
    }

    /** Every item the player carries: inventory, armor and off hand. */
    public static Stream<ItemStack> carried(Player player) {
        return Arrays.stream(player.getInventory().getContents()).filter(item -> !isEmpty(item));
    }
}
