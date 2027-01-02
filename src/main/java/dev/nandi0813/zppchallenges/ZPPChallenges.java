package dev.nandi0813.zppchallenges;

import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.zppchallenges.challenge.ChallengeManager;
import dev.nandi0813.zppchallenges.challenge.Selection;
import dev.nandi0813.zppchallenges.config.Messages;
import dev.nandi0813.zppchallenges.config.Settings;
import dev.nandi0813.zppchallenges.config.YamlFile;
import dev.nandi0813.zppchallenges.data.PlayerDataStore;
import dev.nandi0813.zppchallenges.gui.GuiConfig;
import dev.nandi0813.zppchallenges.gui.LobbyItem;
import dev.nandi0813.zppchallenges.gui.MenuListener;
import dev.nandi0813.zppchallenges.gui.QueueButton;
import dev.nandi0813.zppchallenges.reward.Reward;
import dev.nandi0813.zppchallenges.reward.RewardService;
import dev.nandi0813.zppchallenges.session.SessionListener;
import dev.nandi0813.zppchallenges.session.SessionManager;
import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;
import org.bstats.bukkit.Metrics;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class ZPPChallenges extends JavaPlugin {

    private static final int API_LEVEL = 13;
    private static final long TICK_PERIOD = 5;
    private static final int BSTATS_ID = 36425;

    private Settings settings;
    private Messages messages;
    private GuiConfig guis;
    private ChallengeManager challenges;
    private PlayerDataStore store;
    private SessionManager sessions;
    private Metrics metrics;
    private final Selection selection = new Selection(this);
    private final RewardService rewards = new RewardService(this);

    @Override
    public void onEnable() {
        if (!ZonePracticeApi.isAvailable() || runtimeApiVersion() < API_LEVEL) {
            getLogger().severe("ZonePractice Pro with API 2.16.0 or newer (API level " + API_LEVEL + ") is required.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        try {
            store = new PlayerDataStore(this);
            loadConfigs();
        } catch (InvalidConfigurationException | IOException e) {
            getLogger().severe("Could not start: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        sessions = new SessionManager(this, rewards);
        getServer().getPluginManager().registerEvents(new SessionListener(this, sessions), this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        getServer().getScheduler().runTaskTimer(this, sessions::tick, TICK_PERIOD, TICK_PERIOD);
        ChallengesCommand command = new ChallengesCommand(this);
        getCommand("challenges").setExecutor(command);
        getCommand("challenges").setTabCompleter(command);
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) new ChallengesExpansion(this).register();
        for (Player player : getServer().getOnlinePlayers()) store.load(player);
        metrics = new Metrics(this, BSTATS_ID);
    }

    @Override
    public void onDisable() {
        if (metrics != null) metrics.shutdown();
        if (sessions != null) {
            sessions.dropAll();
            MenuListener.closeAll();
        }
        if (store != null) store.close();
        if (ZonePracticeApi.isAvailable()) ZonePracticeApi.getInstance().getHotbarItemRegistry().unregisterAll(this);
    }

    /** API_VERSION is a constant that the compiler copies, so the running value has to be read like this. */
    private static int runtimeApiVersion() {
        try {
            return ZonePracticeApi.class.getField("API_VERSION").getInt(null);
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    /**
     * Reads every config file. Nothing changes when one of them has a YAML mistake. Running matches keep the
     * challenges they started with.
     */
    void loadConfigs() throws InvalidConfigurationException {
        var newSettings = new Settings(YamlFile.load(this, "config.yml", true));
        var newMessages = new Messages(YamlFile.load(this, "messages.yml", true));
        var newGuis = new GuiConfig(YamlFile.load(this, "guis.yml", true));
        var challengeFile = YamlFile.load(this, "challenges.yml", false);
        var rewardFile = YamlFile.load(this, "rewards.yml", false);

        MenuListener.closeAll();
        settings = newSettings;
        messages = newMessages;
        guis = newGuis;
        challenges = new ChallengeManager(challengeFile, getLogger()::warning);
        rewards.load(rewardFile, getLogger()::warning);
        Set<String> known = rewards.all().stream().map(Reward::id).collect(Collectors.toSet());
        for (String unknown : challenges.unknownRewards(known))
            getLogger().warning("A challenge lists the reward '" + unknown + "', but rewards.yml does not have it switched on");

        lobbyItem();
        queueButton();
    }

    private void lobbyItem() {
        var registry = ZonePracticeApi.getInstance().getHotbarItemRegistry();
        registry.unregister(LobbyItem.ID);
        int slot = guis.slot("LOBBY-ITEM");
        if (!guis.config().getBoolean("LOBBY-ITEM.ENABLED")) return;
        if (slot < 0 || slot > 8) getLogger().warning("LOBBY-ITEM.SLOT in guis.yml must be 0-8");
        else registry.register(this, new LobbyItem(this, slot));
        for (Player player : getServer().getOnlinePlayers())
            if (ZonePracticeApi.getInstance().getPlayerState(player).isInLobby()) registry.refresh(player);
    }

    private void queueButton() {
        var registry = ZonePracticeApi.getInstance().getQueueMenuRegistry();
        registry.unregister(QueueButton.ID);
        if (!guis.config().getBoolean("QUEUE-BUTTON.ENABLED")) return;
        int slot = guis.slot("QUEUE-BUTTON");
        if (slot < 0 || slot > 53) getLogger().warning("QUEUE-BUTTON.SLOT in guis.yml must be 0-53");
        else registry.register(this, new QueueButton(this, slot));
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public GuiConfig guis() {
        return guis;
    }

    public ChallengeManager challenges() {
        return challenges;
    }

    public PlayerDataStore store() {
        return store;
    }

    public Selection selection() {
        return selection;
    }

    public RewardService rewards() {
        return rewards;
    }
}
