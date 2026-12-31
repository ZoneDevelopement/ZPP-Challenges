package dev.nandi0813.zppchallenges.effect;

import dev.nandi0813.zppchallenges.config.Params;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** Builds the effects that challenges.yml can use. */
public final class Effects {

    /** Marks items that were already changed, so an item is not downgraded twice. */
    private static final NamespacedKey DONE = new NamespacedKey("zppchallenges", "done");
    private static final AtomicInteger MODIFIERS = new AtomicInteger();
    private static final double CRIT_MULTIPLIER = 1.5;

    private Effects() {}

    /** @throws IllegalArgumentException with a readable reason when the entry is wrong */
    public static Effect parse(Params params) {
        return switch (params.upper("TYPE", "")) {
            case "REMOVE_ARMOR" -> removeArmor(params.list("SLOTS").stream().map(Effects::armorSlot).toList());
            case "DOWNGRADE_ARMOR" -> downgradeArmor(params.whole("TIERS", 1, 5));
            case "REMOVE_ENCHANTS" -> removeEnchants(target(params));
            case "DURABILITY" -> durability(params.number("PERCENT", 1, 99) / 100);
            case "MAX_HEALTH" -> attribute(Attribute.MAX_HEALTH, params.number("PERCENT", 5, 99) / 100 - 1, true);
            case "ATTRIBUTE" -> parseAttribute(params);
            case "DAMAGE_TAKEN" -> damageTaken(params.number("PERCENT", 101, 1000) / 100);
            case "DAMAGE_DEALT" -> damageDealt(params.number("PERCENT", 0, 99) / 100);
            case "NO_CRITS" -> noCrits();
            case "NO_FOOD_REGEN" -> noFoodRegen();
            case "NO_ABSORPTION" -> noAbsorption();
            case "FOOD_LEVEL" -> foodLevel(params.whole("MAX", 1, 19));
            case "BLOCK_ITEM" -> blockItem(Items.matcher(params.list("ITEMS")));
            case "HALVE_ITEMS" -> halveItems();
            case "SHUFFLE_HOTBAR" -> shuffleHotbar();
            case "KNOCKBACK_TAKEN" -> knockbackTaken(params.number("PERCENT", 101, 1000) / 100);
            case "POTION_EFFECT" -> potionEffect(potionType(params.text("EFFECT")), params.whole("LEVEL", 1, 10) - 1);
            default -> throw new IllegalArgumentException("unknown effect type '" + params.upper("TYPE", "") + "'");
        };
    }

    private static EquipmentSlot armorSlot(String name) {
        return switch (name) {
            case "HEAD" -> EquipmentSlot.HEAD;
            case "CHEST" -> EquipmentSlot.CHEST;
            case "LEGS" -> EquipmentSlot.LEGS;
            case "FEET" -> EquipmentSlot.FEET;
            default -> throw new IllegalArgumentException("SLOTS must be HEAD, CHEST, LEGS or FEET");
        };
    }

    private static Predicate<Material> target(Params params) {
        return switch (params.upper("TARGET", "ARMOR")) {
            case "ARMOR" -> Items::isArmor;
            case "WEAPONS" -> Items::isWeapon;
            case "ALL" -> material -> true;
            default -> throw new IllegalArgumentException("TARGET must be ARMOR, WEAPONS or ALL");
        };
    }

    private static PotionEffectType potionType(String name) {
        PotionEffectType type = Registry.EFFECT.get(NamespacedKey.minecraft(name.toLowerCase(java.util.Locale.ROOT)));
        if (type == null) throw new IllegalArgumentException("unknown potion effect '" + name + "'");
        return type;
    }

    private static Effect parseAttribute(Params params) {
        String name = params.text("ATTRIBUTE").toLowerCase(java.util.Locale.ROOT);
        Attribute attribute = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(name));
        if (attribute == null) throw new IllegalArgumentException("unknown attribute '" + name + "'");
        if (params.values().containsKey("PERCENT"))
            return attribute(attribute, params.number("PERCENT", 0, 1000) / 100 - 1, true);
        return attribute(attribute, params.number("ADD", -1000, 1000), false);
    }

    private static Effect removeArmor(List<EquipmentSlot> slots) {
        return new Effect() {
            @Override
            public boolean affects(Player player) {
                return slots.stream().anyMatch(slot -> !Items.isEmpty(player.getInventory().getItem(slot)));
            }

            @Override
            public void onKit(Player player) {
                for (EquipmentSlot slot : slots) player.getInventory().setItem(slot, null);
            }

            @Override
            public void tick(Player player) {
                PlayerInventory inventory = player.getInventory();
                for (EquipmentSlot slot : slots) {
                    ItemStack worn = inventory.getItem(slot);
                    if (Items.isEmpty(worn)) continue;
                    inventory.setItem(slot, null);
                    inventory.addItem(worn).values().forEach(rest ->
                            player.getWorld().dropItemNaturally(player.getLocation(), rest));
                }
            }
        };
    }

    /** The same armor piece some tiers lower. Leather is the lowest; turtle shells and elytras stay. */
    static Material downgrade(Material material, int tiers) {
        String name = material.name();
        int split = name.lastIndexOf('_');
        if (split < 0 || !Items.isArmor(material)) return material;
        String tier = name.substring(0, split);
        for (int i = 0; i < tiers; i++) {
            tier = switch (tier) {
                case "NETHERITE" -> "DIAMOND";
                case "DIAMOND" -> "IRON";
                case "IRON" -> "CHAINMAIL";
                case "CHAINMAIL", "GOLDEN", "COPPER" -> "LEATHER";
                default -> tier;
            };
        }
        return Material.valueOf(tier + name.substring(split));
    }

    private static Effect downgradeArmor(int tiers) {
        return new Effect() {
            @Override
            public boolean affects(Player player) {
                return Items.carried(player).anyMatch(this::downgradable);
            }

            private boolean downgradable(ItemStack item) {
                return !isDone(item) && downgrade(item.getType(), tiers) != item.getType();
            }

            @Override
            public void onKit(Player player) {
                tick(player);
            }

            @Override
            public void tick(Player player) {
                replaceItems(player, item -> {
                    if (!downgradable(item)) return item;
                    ItemStack lower = item.withType(downgrade(item.getType(), tiers));
                    lower.editMeta(meta -> {
                        meta.getPersistentDataContainer().set(DONE, PersistentDataType.BOOLEAN, true);
                        if (meta instanceof Damageable damageable && damageable.hasDamage())
                            damageable.setDamage(Math.min(damageable.getDamage(), lower.getType().getMaxDurability() - 1));
                    });
                    return lower;
                });
            }
        };
    }

    private static boolean isDone(ItemStack item) {
        return item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().has(DONE);
    }

    /** Writes back only the slots that changed, so a running item use is not interrupted. */
    private static void replaceItems(Player player, UnaryOperator<ItemStack> change) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (Items.isEmpty(item)) continue;
            ItemStack changed = change.apply(item);
            if (changed != item) inventory.setItem(slot, changed);
        }
    }

    private static Effect removeEnchants(Predicate<Material> target) {
        return new Effect() {
            private boolean enchanted(ItemStack item) {
                return target.test(item.getType()) && !item.getEnchantments().isEmpty();
            }

            @Override
            public boolean affects(Player player) {
                return Items.carried(player).anyMatch(this::enchanted);
            }

            @Override
            public void onKit(Player player) {
                tick(player);
            }

            @Override
            public void tick(Player player) {
                replaceItems(player, item -> {
                    if (!enchanted(item)) return item;
                    ItemStack plain = item.clone();
                    plain.removeEnchantments();
                    return plain;
                });
            }
        };
    }

    private static Effect durability(double part) {
        return new Effect() {
            private boolean wears(ItemStack item) {
                return Items.isArmor(item.getType()) && !item.getItemMeta().isUnbreakable();
            }

            @Override
            public boolean affects(Player player) {
                return Items.carried(player).anyMatch(this::wears);
            }

            @Override
            public void onKit(Player player) {
                replaceItems(player, item -> {
                    if (!wears(item)) return item;
                    ItemStack rusty = item.clone();
                    rusty.editMeta(Damageable.class, meta -> {
                        int max = item.getType().getMaxDurability();
                        meta.setDamage(Math.max(meta.getDamage(), max - Math.max(1, (int) (max * part))));
                    });
                    return rusty;
                });
            }
        };
    }

    private static Effect attribute(Attribute attribute, double amount, boolean multiply) {
        NamespacedKey key = new NamespacedKey("zppchallenges", "modifier_" + MODIFIERS.incrementAndGet());
        AttributeModifier modifier = new AttributeModifier(key, amount, multiply
                ? AttributeModifier.Operation.MULTIPLY_SCALAR_1 : AttributeModifier.Operation.ADD_NUMBER);
        return new Effect() {
            @Override
            public void onKit(Player player) {
                tick(player);
            }

            @Override
            public void tick(Player player) {
                AttributeInstance instance = player.getAttribute(attribute);
                // Transient: it is never written to the player file, so a crash cannot leave it behind.
                if (instance != null && instance.getModifier(key) == null) instance.addTransientModifier(modifier);
                if (attribute == Attribute.MAX_HEALTH && instance != null && player.getHealth() > instance.getValue())
                    player.setHealth(instance.getValue());
            }

            @Override
            public void clear(Player player) {
                AttributeInstance instance = player.getAttribute(attribute);
                if (instance != null) instance.removeModifier(key);
            }
        };
    }

    private static Effect damageTaken(double factor) {
        return new Effect() {
            @Override
            public void onDamageTaken(EntityDamageEvent event) {
                event.setDamage(event.getDamage() * factor);
            }
        };
    }

    private static Effect damageDealt(double factor) {
        return new Effect() {
            @Override
            public void onDamageDealt(EntityDamageByEntityEvent event) {
                event.setDamage(event.getDamage() * factor);
            }
        };
    }

    private static Effect noCrits() {
        return new Effect() {
            @Override
            public void onDamageDealt(EntityDamageByEntityEvent event) {
                if (event.isCritical()) event.setDamage(event.getDamage() / CRIT_MULTIPLIER);
            }
        };
    }

    private static Effect noFoodRegen() {
        return new Effect() {
            @Override
            public void onRegain(EntityRegainHealthEvent event) {
                if (event.getRegainReason() == RegainReason.SATIATED || event.getRegainReason() == RegainReason.REGEN)
                    event.setCancelled(true);
            }
        };
    }

    private static Effect noAbsorption() {
        return new Effect() {
            @Override
            public boolean affects(Player player) {
                return Items.carried(player).anyMatch(item -> switch (item.getType()) {
                    case GOLDEN_APPLE, ENCHANTED_GOLDEN_APPLE, TOTEM_OF_UNDYING -> true;
                    default -> false;
                });
            }

            @Override
            public void onPotionEffect(EntityPotionEffectEvent event) {
                if (event.getNewEffect() != null && event.getNewEffect().getType().equals(PotionEffectType.ABSORPTION))
                    event.setCancelled(true);
            }
        };
    }

    private static Effect foodLevel(int max) {
        return new Effect() {
            @Override
            public int maxFood() {
                return max;
            }

            @Override
            public void tick(Player player) {
                if (player.getFoodLevel() > max) player.setFoodLevel(max);
                if (player.getSaturation() > 0) player.setSaturation(0);
            }
        };
    }

    private static Effect blockItem(Predicate<Material> blocked) {
        return new Effect() {
            @Override
            public boolean affects(Player player) {
                return Items.carried(player).anyMatch(this::blocks);
            }

            @Override
            public boolean blocks(ItemStack item) {
                return !Items.isEmpty(item) && blocked.test(item.getType());
            }

            @Override
            public void tick(Player player) {
                if (player.hasActiveItem() && blocks(player.getActiveItem())) player.clearActiveItem();
            }
        };
    }

    private static Effect halveItems() {
        return new Effect() {
            @Override
            public boolean affects(Player player) {
                return Items.carried(player).anyMatch(item -> item.getAmount() > 1);
            }

            @Override
            public void onKit(Player player) {
                replaceItems(player, item -> item.getAmount() < 2 ? item : item.asQuantity((item.getAmount() + 1) / 2));
            }
        };
    }

    private static Effect shuffleHotbar() {
        return new Effect() {
            @Override
            public boolean affects(Player player) {
                int items = 0;
                for (int slot = 0; slot < 9; slot++) if (!Items.isEmpty(player.getInventory().getItem(slot))) items++;
                return items > 1;
            }

            @Override
            public void onKit(Player player) {
                List<ItemStack> hotbar = new ArrayList<>();
                for (int slot = 0; slot < 9; slot++) hotbar.add(player.getInventory().getItem(slot));
                Collections.shuffle(hotbar);
                for (int slot = 0; slot < 9; slot++) player.getInventory().setItem(slot, hotbar.get(slot));
            }
        };
    }

    private static Effect knockbackTaken(double factor) {
        return new Effect() {
            @Override
            public Vector onKnockback(Vector knockback) {
                return knockback.multiply(factor);
            }
        };
    }

    private static Effect potionEffect(PotionEffectType type, int amplifier) {
        PotionEffect effect = new PotionEffect(type, PotionEffect.INFINITE_DURATION, amplifier, false, false, true);
        return new Effect() {
            @Override
            public void tick(Player player) {
                // The core clears effects a few ticks into every round; milk clears them too.
                PotionEffect active = player.getPotionEffect(type);
                if (active == null || active.getAmplifier() < amplifier) player.addPotionEffect(effect);
            }

            @Override
            public void clear(Player player) {
                player.removePotionEffect(type);
            }
        };
    }
}
