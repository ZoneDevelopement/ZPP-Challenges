package dev.nandi0813.zppchallenges.session;

import dev.nandi0813.api.Interface.Match;
import dev.nandi0813.zppchallenges.challenge.Goal;
import dev.nandi0813.zppchallenges.challenge.Selection.Active;
import dev.nandi0813.zppchallenges.effect.Effect;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.entity.Player;

/** One player's challenges in one match. */
final class Session {

    /** Which challenges paid off, decided once when the winner is known. */
    record Result(List<Active> paid, int bonus) {}

    final Player player;
    final Match match;
    final List<Active> active;
    final List<Effect> effects;
    /** Ids of challenges whose handicap cost the player something. */
    final Set<String> felt = new HashSet<>();
    boolean kitGiven;
    int hitsTaken;
    /** Tick of the last explosion damage whose knockback was not raised yet. */
    int explosionTick = -10;
    Goal.Outcome outcome;
    Result result;
    int extraElo;

    Session(Player player, Match match, List<Active> active) {
        this.player = player;
        this.match = match;
        this.active = active;
        this.effects = active.stream().flatMap(entry -> entry.level().effects().stream()).toList();
    }

    void noteFelt() {
        for (Active entry : active)
            if (!felt.contains(entry.challenge().id())
                    && entry.level().effects().stream().anyMatch(effect -> effect.affects(player)))
                felt.add(entry.challenge().id());
    }

    void clear() {
        for (Effect effect : effects) effect.clear(player);
    }

    /** A handicap pays when it was felt, a goal when it was reached. */
    boolean pays(Active entry) {
        boolean handicap = entry.level().effects().isEmpty() || felt.contains(entry.challenge().id());
        return handicap && goalsReached(entry);
    }

    boolean goalsReached(Active entry) {
        return entry.level().goals().stream().allMatch(goal -> outcome != null && goal.reached().test(outcome));
    }
}
