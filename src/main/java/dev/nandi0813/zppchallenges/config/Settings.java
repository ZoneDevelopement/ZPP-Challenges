package dev.nandi0813.zppchallenges.config;

import dev.nandi0813.api.Interface.Match;
import org.bukkit.configuration.ConfigurationSection;

/** config.yml */
public record Settings(
        int maxActive,
        int maxBonus,
        boolean ranked,
        boolean unranked,
        boolean duelRequests,
        boolean party,
        boolean bots,
        int minSeconds,
        int dailyWinsPerOpponent,
        boolean blockSameIp,
        boolean showOpponent,
        boolean title) {

    public Settings(ConfigurationSection config) {
        this(Math.max(1, config.getInt("MAX-ACTIVE")), Math.max(0, config.getInt("MAX-BONUS")),
                config.getBoolean("MATCHES.RANKED-QUEUE"), config.getBoolean("MATCHES.UNRANKED-QUEUE"),
                config.getBoolean("MATCHES.DUEL-REQUESTS"), config.getBoolean("MATCHES.PARTY"),
                config.getBoolean("MATCHES.BOTS"), config.getInt("ANTI-FARM.MIN-SECONDS"),
                config.getInt("ANTI-FARM.DAILY-WINS-PER-OPPONENT"),
                config.getBoolean("ANTI-FARM.BLOCK-SAME-IP"), config.getBoolean("SHOW-TO-OPPONENT"),
                config.getBoolean("START-TITLE"));
    }

    /** True when challenges are active in this kind of match. */
    public boolean counts(Match match) {
        return switch (match.getMatchType()) {
            case DUEL -> !match.isQueueMatch() ? duelRequests : match.isRanked() ? ranked : unranked;
            case PARTY_FFA, PARTY_SPLIT, PARTY_VS_PARTY -> party;
            case BOT -> bots;
            case UNKNOWN -> false;
        };
    }
}
