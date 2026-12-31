package dev.nandi0813.zppchallenges.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

/** Loads the config files of the plugin folder. */
public final class YamlFile {

    private YamlFile() {}

    /**
     * Reads a file and creates it on the first start.
     * @param withDefaults true when missing keys fall back to the bundled file; false when the owner may delete entries
     * @throws InvalidConfigurationException when the YAML has a mistake; the message names the file
     */
    public static YamlConfiguration load(Plugin plugin, String name, boolean withDefaults)
            throws InvalidConfigurationException {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) plugin.saveResource(name, false);

        YamlConfiguration config = new YamlConfiguration();
        try {
            config.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            throw new InvalidConfigurationException(name + ": " + e.getMessage(), e);
        }
        if (withDefaults) {
            InputStream bundled = plugin.getResource(name);
            if (bundled != null) config.setDefaults(YamlConfiguration.loadConfiguration(
                    new InputStreamReader(bundled, StandardCharsets.UTF_8)));
        }
        return config;
    }
}
