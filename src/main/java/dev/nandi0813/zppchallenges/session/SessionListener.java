package dev.nandi0813.zppchallenges.session;

import dev.nandi0813.api.Enum.FightType;
import dev.nandi0813.api.Event.EloGainEvent;
import dev.nandi0813.api.Event.KitAppliedEvent;
import dev.nandi0813.api.Event.Match.BotMatchEndEvent;
import dev.nandi0813.api.Event.Match.MatchEndEvent;
import dev.nandi0813.api.Event.Match.MatchRoundEndEvent;
import dev.nandi0813.api.Event.Match.MatchStartEvent;
import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.config.Text;
import dev.nandi0813.zppchallenges.effect.Effect;
import dev.nandi0813.zppchallenges.effect.Items;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/** Passes game events to the sessions. */
public final class SessionListener implements Listener {

    /** The core applies TNT knockback one tick after the damage. */
    private static final int KNOCKBACK_TICKS = 2;
    private static final ItemStack TOTEM = ItemStack.of(Material.TOTEM_OF_UNDYING);

    private final ZPPChallenges plugin;
    private final SessionManager sessions;

    public SessionListener(ZPPChallenges plugin, SessionManager sessions) {
        this.plugin = plugin;
        this.sessions = sessions;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.store().load(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        sessions.drop(event.getPlayer());
        plugin.store().unload(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMatchStart(MatchStartEvent event) {
        sessions.start(event.getMatch());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onKit(KitAppliedEvent event) {
        if (event.getFightType() == FightType.MATCH) sessions.kitGiven(event.getPlayer());
    }

    @EventHandler
    public void onRoundEnd(MatchRoundEndEvent event) {
        sessions.roundEnded(event.getMatch(), event.getRound());
    }

    @EventHandler
    public void onEloGain(EloGainEvent event) {
        event.setGain(sessions.eloGain(event.getPlayer(), event.getMatch(), event.getGain()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMatchEnd(MatchEndEvent event) {
        sessions.matchEnded(event.getMatch(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBotMatchEnd(BotMatchEndEvent event) {
        // Bot matches fire no round end event.
        sessions.roundEnded(event.getMatch(), event.getHumanRounds() + event.getBotRounds() + event.getDrawRounds());
        sessions.matchEnded(event.getMatch(), event.getOutcome() == BotMatchEndEvent.Outcome.HUMAN_WIN);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent byEntity) dealt(byEntity);
        if (event.isCancelled() || !(event.getEntity() instanceof Player victim)) return;
        Session session = sessions.get(victim);
        if (session == null) return;
        if (event.getCause() == DamageCause.ENTITY_EXPLOSION || event.getCause() == DamageCause.BLOCK_EXPLOSION)
            session.explosionTick = Bukkit.getCurrentTick();
        for (Effect effect : session.effects) effect.onDamageTaken(event);
    }

    private void dealt(EntityDamageByEntityEvent event) {
        Player attacker = attacker(event);
        Session session = attacker == null ? null : sessions.get(attacker);
        if (session == null) return;

        ItemStack hand = attacker.getInventory().getItemInMainHand();
        boolean melee = event.getCause() == DamageCause.ENTITY_ATTACK || event.getCause() == DamageCause.ENTITY_SWEEP_ATTACK;
        if (melee && Items.isWeapon(hand.getType()) && blocked(session, hand)) {
            event.setCancelled(true);
            return;
        }
        for (Effect effect : session.effects) effect.onDamageDealt(event);
    }

    private static Player attacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) return player;
        return event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player player
                ? player : null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Session session = sessions.get(victim);
        Player attacker = session == null ? null : attacker(event);
        if (attacker != null && !attacker.equals(victim)) session.hitsTaken++;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRegain(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Session session = sessions.get(player);
        if (session != null) for (Effect effect : session.effects) effect.onRegain(event);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotionEffect(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Session session = sessions.get(player);
        if (session != null) for (Effect effect : session.effects) effect.onPotionEffect(event);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Session session = sessions.get(player);
        if (session != null) for (Effect effect : session.effects)
            event.setFoodLevel(Math.min(event.getFoodLevel(), effect.maxFood()));
    }

    /**
     * Raises the resulting velocity and not only the knockback, because ladders with their own knockback set the
     * velocity just before this event.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onKnockback(EntityKnockbackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Session session = sessions.get(player);
        if (session == null) return;
        session.explosionTick = -1;
        Vector before = player.getVelocity();
        Vector after = before.clone().add(event.getKnockback());
        for (Effect effect : session.effects) after = effect.onKnockback(after);
        event.setKnockback(after.subtract(before));
    }

    /** TNT ladders cancel the explosion knockback and set their own velocity a tick later. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVelocity(PlayerVelocityEvent event) {
        Session session = sessions.get(event.getPlayer());
        if (session == null || session.explosionTick < Bukkit.getCurrentTick() - KNOCKBACK_TICKS) return;
        session.explosionTick = -1;
        for (Effect effect : session.effects) event.setVelocity(effect.onKnockback(event.getVelocity()));
    }

    // Not ignoreCancelled: a right click in the air counts as cancelled, but it still uses the item.
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || event.getItem() == null) return;
        Session session = sessions.get(event.getPlayer());
        if (session == null || !blocked(session, event.getItem())) return;
        event.setUseItemInHand(Event.Result.DENY);
        event.getPlayer().sendActionBar(Text.mm(plugin.messages().raw("MATCH.ITEM-BLOCKED")));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Session session = sessions.get(event.getPlayer());
        if (session != null && blocked(session, event.getItem())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTotem(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Session session = sessions.get(player);
        if (session != null && blocked(session, TOTEM)) event.setCancelled(true);
    }

    private static boolean blocked(Session session, ItemStack item) {
        return session.effects.stream().anyMatch(effect -> effect.blocks(item));
    }
}
