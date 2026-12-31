package dev.nandi0813.zppchallenges.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Player files in playerdata/. One thread does all file work in order, so a rejoin never reads an unfinished save. */
public final class PlayerDataStore {

    private final Plugin plugin;
    private final Path folder;
    private final Map<UUID, PlayerData> online = new ConcurrentHashMap<>();
    private final ExecutorService files =
            Executors.newSingleThreadExecutor(task -> new Thread(task, "ZPP-Challenges files"));

    public PlayerDataStore(Plugin plugin) throws IOException {
        this.plugin = plugin;
        this.folder = Files.createDirectories(plugin.getDataFolder().toPath().resolve("playerdata"));
    }

    /** The data of an online player, or null while it still loads. */
    public PlayerData get(UUID uuid) {
        return online.get(uuid);
    }

    public void load(Player player) {
        UUID uuid = player.getUniqueId();
        files.execute(() -> {
            PlayerData data = read(uuid);
            if (!plugin.isEnabled()) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) online.put(uuid, data);
            });
        });
    }

    private PlayerData read(UUID uuid) {
        Path file = file(uuid);
        if (!Files.exists(file)) return new PlayerData(uuid);
        try {
            YamlConfiguration config = new YamlConfiguration();
            config.loadFromString(Files.readString(file, StandardCharsets.UTF_8));
            return new PlayerData(uuid, config);
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().warning("Could not read " + file + ", it is kept as .damaged: " + e.getMessage());
            try {
                Files.move(file, file.resolveSibling(uuid + ".yml.damaged"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveFailed) {
                plugin.getLogger().warning("Could not keep it: " + moveFailed.getMessage());
            }
            return new PlayerData(uuid);
        }
    }

    public void unload(UUID uuid) {
        PlayerData data = online.remove(uuid);
        if (data != null) save(data);
    }

    public void save(PlayerData data) {
        String yaml = data.toYaml();
        files.execute(() -> {
            Path file = file(data.uuid());
            Path temp = file.resolveSibling(data.uuid() + ".yml.tmp");
            try {
                Files.writeString(temp, yaml, StandardCharsets.UTF_8);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                plugin.getLogger().warning("Could not save " + file + ": " + e.getMessage());
            }
        });
    }

    /** Saves everyone and waits for the files. */
    public void close() {
        online.values().forEach(this::save);
        online.clear();
        files.shutdown();
        try {
            if (!files.awaitTermination(10, TimeUnit.SECONDS)) plugin.getLogger().warning("Player files were not saved in time");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Path file(UUID uuid) {
        return folder.resolve(uuid + ".yml");
    }
}
