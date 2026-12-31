package dev.nandi0813.zppchallenges.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

/** Config text: %key% replacement and MiniMessage. */
public final class Text {

    private Text() {}

    /** Replaces %key% with the value that follows it: fill(text, "player", name, "bonus", 50). */
    public static String fill(String text, Object... pairs) {
        for (int i = 0; i < pairs.length; i += 2) text = text.replace("%" + pairs[i] + "%", String.valueOf(pairs[i + 1]));
        return text;
    }

    public static Component mm(String text, Object... pairs) {
        return MiniMessage.miniMessage().deserialize(fill(text, pairs));
    }

    /** Item names and lore are italic unless told otherwise. */
    public static Component item(String text) {
        return mm(text).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String bar(int done, int goal, int length, String on, String off) {
        int filled = goal <= 0 ? length : Math.clamp((long) done * length / goal, 0, length);
        return on + "■".repeat(filled) + off + "■".repeat(length - filled);
    }
}
