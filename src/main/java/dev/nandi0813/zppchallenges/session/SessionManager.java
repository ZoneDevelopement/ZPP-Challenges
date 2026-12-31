package dev.nandi0813.zppchallenges.session;

import dev.nandi0813.api.Enum.MatchType;
import dev.nandi0813.api.Interface.Match;
import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.challenge.Challenge;
import dev.nandi0813.zppchallenges.challenge.Goal;
import dev.nandi0813.zppchallenges.challenge.Selection.Active;
import dev.nandi0813.zppchallenges.config.Text;
import dev.nandi0813.zppchallenges.data.PlayerData;
import dev.nandi0813.zppchallenges.effect.Effect;
import dev.nandi0813.zppchallenges.reward.RewardService;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

/** Starts, enforces and settles the challenges of running matches. Main thread only. */
public final class SessionManager {

    private final ZPPChallenges plugin;
    private final RewardService rewards;
    private final Map<UUID, Session> sessions = new HashMap<>();

    public SessionManager(ZPPChallenges plugin, RewardService rewards) {
        this.plugin = plugin;
        this.rewards = rewards;
    }

    Session get(Player player) {
        return sessions.get(player.getUniqueId());
    }

    void start(Match match) {
        if (!plugin.settings().counts(match) || !statsCount(match)) return;

        for (Player player : List.copyOf(match.getPlayers())) {
            PlayerData data = plugin.store().get(player.getUniqueId());
            if (data == null) continue;
            List<Active> active = plugin.selection().active(player, data).stream()
                    .filter(entry -> entry.challenge().allows(match.getLadderName()))
                    .toList();
            if (active.isEmpty()) continue;

            Player opponent = opponent(match, player);
            if (opponent != null && opponentLimitReached(data, opponent)) {
                plugin.messages().send(player, "MATCH.OPPONENT-LIMIT", "opponent", opponent.getName(),
                        "max", plugin.settings().dailyWinsPerOpponent());
                continue;
            }
            if (opponent != null && plugin.settings().blockSameIp() && sameIp(player, opponent)) {
                plugin.messages().send(player, "MATCH.SAME-IP");
                continue;
            }
            sessions.put(player.getUniqueId(), new Session(player, match, active));
            announce(player, match, active);
        }
    }

    private void announce(Player player, Match match, List<Active> active) {
        int bonus = plugin.selection().bonus(active);
        String names = names(active);
        plugin.messages().send(player, "MATCH.STARTED", "challenges", names, "bonus", bonus);
        if (plugin.settings().title()) player.showTitle(Title.title(
                Text.mm(plugin.messages().raw("MATCH.TITLE", "bonus", bonus)),
                Text.mm(plugin.messages().raw("MATCH.SUBTITLE", "bonus", bonus, "count", active.size()))));
        if (!plugin.settings().showOpponent()) return;
        for (Player other : match.getPlayers())
            if (!other.equals(player))
                plugin.messages().send(other, "MATCH.OPPONENT", "player", player.getName(), "challenges", names);
    }

    static String names(List<Active> active) {
        return active.stream().map(entry -> entry.challenge().name() + "<reset>").collect(Collectors.joining("<gray>, "));
    }

    /** Bot matches never save statistics, but the owner can allow challenges in them. */
    private static boolean statsCount(Match match) {
        return match.getMatchType() == MatchType.BOT || match.isStatsEnabled();
    }

    private static Player opponent(Match match, Player player) {
        List<Player> others = match.getPlayers().stream().filter(other -> !other.equals(player)).toList();
        return others.size() == 1 ? others.getFirst() : null;
    }

    private static boolean sameIp(Player player, Player other) {
        InetSocketAddress first = player.getAddress();
        InetSocketAddress second = other.getAddress();
        return first != null && second != null && first.getAddress().equals(second.getAddress());
    }

    private static String opponentKey(UUID opponent) {
        return "opponent-" + opponent;
    }

    private boolean opponentLimitReached(PlayerData data, Player opponent) {
        int max = plugin.settings().dailyWinsPerOpponent();
        return max > 0 && data.today(opponentKey(opponent.getUniqueId())) >= max;
    }

    void kitGiven(Player player) {
        Session session = get(player);
        if (session == null) return;
        session.kitGiven = true;
        session.noteFelt();
        for (Effect effect : session.effects) effect.onKit(player);
    }

    /** Keeps handicaps in place and drops sessions whose match is gone, for example after a failed start. */
    public void tick() {
        for (Session session : new ArrayList<>(sessions.values())) {
            Player player = session.player;
            if (ZonePracticeApi.getInstance().getMatch(player) != session.match) {
                drop(player);
                continue;
            }
            if (!session.kitGiven || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) continue;
            session.noteFelt();
            for (Effect effect : session.effects) effect.tick(player);
        }
    }

    void roundEnded(Match match, int round) {
        for (Session session : sessions.values()) {
            if (session.match != match) continue;
            Player player = session.player;
            var maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
            double health = player.isDead() || maxHealth == null ? 0 : player.getHealth() / maxHealth.getValue() * 100;
            session.outcome = new Goal.Outcome(
                    match.getDurationSeconds(), round, match.getWinsNeeded(), health, session.hitsTaken);
        }
    }

    /** Called when the winner is known: before elo is given, and again at the end of the match. */
    private Session.Result settle(Session session) {
        if (session.result != null) return session.result;
        boolean longEnough = session.match.getDurationSeconds() >= plugin.settings().minSeconds();
        List<Active> paid = !longEnough || !statsCount(session.match)
                ? List.of() : session.active.stream().filter(session::pays).toList();
        session.result = new Session.Result(paid, plugin.selection().bonus(paid));
        return session.result;
    }

    int eloGain(Player winner, Match match, int gain) {
        Session session = get(winner);
        if (session == null || session.match != match) return gain;
        List<Challenge.Level> levels = settle(session).paid().stream().map(Active::level).toList();
        int raised = (int) Math.round(gain * rewards.eloMultiplier(winner, match, levels));
        session.extraElo = raised - gain;
        return raised;
    }

    /** @param botWin true when the player won a bot match, which has no winner in the API */
    void matchEnded(Match match, boolean botWin) {
        List<Player> winners = match.getWinners();
        for (Session session : new ArrayList<>(sessions.values())) {
            if (session.match != match) continue;
            Player player = session.player;
            Player opponent = opponent(match, player);
            drop(player);
            if (!botWin && !winners.contains(player)) continue;
            PlayerData data = plugin.store().get(player.getUniqueId());
            if (data == null) continue;

            Session.Result result = settle(session);
            if (match.getDurationSeconds() < plugin.settings().minSeconds()) {
                plugin.messages().send(player, "MATCH.TOO-SHORT", "seconds", plugin.settings().minSeconds());
                continue;
            }
            List<String> given = List.of();
            if (!result.paid().isEmpty()) {
                if (opponent != null) data.addToday(opponentKey(opponent.getUniqueId()));
                given = rewards.give(player, data, match, opponent, result.paid(), result.bonus(), session.extraElo);
                plugin.store().save(data);
            }
            summary(session, result, given);
        }
    }

    private void summary(Session session, Session.Result result, List<String> given) {
        var messages = plugin.messages();
        List<String> challenges = session.active.stream().map(entry -> {
            String line = result.paid().contains(entry) ? "SUMMARY.PAID"
                    : session.goalsReached(entry) ? "SUMMARY.NO-EFFECT" : "SUMMARY.GOAL-MISSED";
            return messages.raw(line, "challenge", entry.challenge().name() + "<reset>", "bonus", entry.level().bonus());
        }).toList();
        for (String line : messages.list("SUMMARY.LINES")) {
            if (line.contains("%challenges%")) challenges.forEach(text -> session.player.sendMessage(Text.mm(text)));
            else if (line.contains("%rewards%")) {
                if (given.isEmpty()) session.player.sendMessage(Text.mm(messages.raw("SUMMARY.NO-REWARD")));
                given.forEach(text -> session.player.sendMessage(Text.mm(text)));
            } else session.player.sendMessage(Text.mm(line, "bonus", result.bonus()));
        }
    }

    void drop(Player player) {
        Session session = sessions.remove(player.getUniqueId());
        if (session != null) session.clear();
    }

    public void dropAll() {
        for (Session session : new ArrayList<>(sessions.values())) drop(session.player);
    }
}
