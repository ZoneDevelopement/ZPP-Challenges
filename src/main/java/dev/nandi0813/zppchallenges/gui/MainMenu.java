package dev.nandi0813.zppchallenges.gui;

import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.challenge.Category;
import dev.nandi0813.zppchallenges.challenge.Challenge;
import dev.nandi0813.zppchallenges.challenge.Selection;
import dev.nandi0813.zppchallenges.challenge.Selection.Active;
import dev.nandi0813.zppchallenges.config.Text;
import dev.nandi0813.zppchallenges.data.PlayerData;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;

/** Profile, categories and the active challenges. */
public final class MainMenu extends Menu {

    private static final int BAR_LENGTH = 10;

    MainMenu(ZPPChallenges plugin, Player viewer, PlayerData data) {
        super(plugin, viewer, data, 6, plugin.guis().title("MAIN"));
    }

    /** Opens the menu, or tells the player that their data still loads. */
    public static void open(ZPPChallenges plugin, Player player) {
        PlayerData data = plugin.store().get(player.getUniqueId());
        if (data == null) {
            plugin.messages().send(player, "LOADING");
            return;
        }
        plugin.guis().sound(player, "OPEN");
        new MainMenu(plugin, player, data).open();
    }

    @Override
    protected void draw() {
        List<Active> active = plugin.selection().active(viewer, data);
        int bonus = plugin.selection().bonus(active);
        int max = plugin.settings().maxActive();

        set(gui().slot("MAIN.PROFILE"), GuiConfig.head(gui().icon("MAIN.PROFILE", NO_BLOCKS,
                "player", viewer.getName(), "active", active.size(), "max", max, "bonus", bonus,
                "wins", data.totalWins()), viewer), null);
        categories(active);

        List<Integer> places = gui().slots("MAIN.ACTIVE-SLOTS");
        for (int i = 0; i < Math.min(places.size(), max); i++) {
            if (i >= active.size()) {
                set(places.get(i), gui().icon("MAIN.EMPTY", NO_BLOCKS, "number", i + 1), null);
                continue;
            }
            Active entry = active.get(i);
            set(places.get(i), GuiConfig.glowing(gui().icon(entry.challenge().icon(), "MAIN.ACTIVE",
                    Map.of("description", entry.challenge().description()),
                    "challenge", entry.challenge().name(), "bonus", entry.level().bonus(),
                    "level", CategoryMenu.levelName(entry.challenge(), entry.number())), true), click -> remove(entry.challenge()));
        }

        button("MAIN.REWARDS", click -> {
            gui().sound(viewer, "PAGE");
            new RewardsMenu(plugin, viewer, data).open();
        });
        closeButton();
        button("MAIN.CLEAR", click -> {
            if (active.isEmpty() || Selection.inMatch(viewer)) {
                gui().sound(viewer, "DENIED");
                return;
            }
            gui().sound(viewer, "PAGE");
            new ConfirmMenu(plugin, viewer, data).open();
        });
    }

    private void categories(List<Active> active) {
        List<Category> shown = Arrays.stream(Category.values())
                .filter(category -> !plugin.challenges().in(category).isEmpty())
                .toList();
        List<Integer> columns = Layout.columns(shown.size());
        int row = plugin.guis().config().getInt("MAIN.CATEGORY-ROW");
        for (int i = 0; i < shown.size(); i++) {
            Category category = shown.get(i);
            int total = plugin.challenges().in(category).size();
            int on = (int) active.stream().filter(entry -> entry.challenge().category() == category).count();
            String path = "CATEGORIES." + category;
            var icon = gui().icon(path, Map.of("status", gui().config().getStringList("CATEGORY-STATUS")),
                    "active", on, "total", total,
                    "bar", Text.bar(on, total, BAR_LENGTH, gui().text("BAR.FILLED"), gui().text("BAR.EMPTY")));
            set(row * 9 + columns.get(i), GuiConfig.glowing(icon, on > 0), click -> {
                gui().sound(viewer, "PAGE");
                new CategoryMenu(plugin, viewer, data, category, 0).open();
            });
        }
    }

    private void remove(Challenge challenge) {
        if (Selection.inMatch(viewer)) {
            gui().sound(viewer, "DENIED");
            return;
        }
        plugin.selection().turnOff(data, challenge);
        gui().sound(viewer, "TURN-OFF");
        redraw();
    }
}
