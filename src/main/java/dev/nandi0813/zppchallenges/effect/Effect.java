package dev.nandi0813.zppchallenges.effect;

import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/** One handicap. Holds no player state, so one instance serves every player. Main thread only. */
public interface Effect {

    /** Changes a fresh kit. Called after every kit the core gives. */
    default void onKit(Player player) {}

    /** Keeps the handicap in place, every few ticks after the first kit. */
    default void tick(Player player) {}

    /** Undoes what stays on the player after the match. */
    default void clear(Player player) {}

    /** True when the handicap costs the player something with what they carry now. Asked before onKit and tick. */
    default boolean affects(Player player) {
        return true;
    }

    /** True when the player may not use this item. */
    default boolean blocks(ItemStack item) {
        return false;
    }

    default void onDamageTaken(EntityDamageEvent event) {}

    default void onDamageDealt(EntityDamageByEntityEvent event) {}

    default void onRegain(EntityRegainHealthEvent event) {}

    default void onPotionEffect(EntityPotionEffectEvent event) {}

    /** The highest food level the player may have. */
    default int maxFood() {
        return 20;
    }

    default Vector onKnockback(Vector knockback) {
        return knockback;
    }
}
