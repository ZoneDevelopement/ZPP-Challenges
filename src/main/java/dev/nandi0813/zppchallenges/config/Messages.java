package dev.nandi0813.zppchallenges.config;

import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;

/** messages.yml */
public record Messages(ConfigurationSection config) {

    public String raw(String path, Object... pairs) {
        return Text.fill(config.getString(path, path), pairs);
    }

    public List<String> list(String path) {
        return config.getStringList(path);
    }

    public void send(CommandSender receiver, String path, Object... pairs) {
        receiver.sendMessage(Text.mm(raw("PREFIX") + raw(path, pairs)));
    }
}
