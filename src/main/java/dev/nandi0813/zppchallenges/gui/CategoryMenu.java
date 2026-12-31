package dev.nandi0813.zppchallenges.gui;

import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.challenge.Category;
import dev.nandi0813.zppchallenges.challenge.Challenge;
import dev.nandi0813.zppchallenges.challenge.Selection;
import dev.nandi0813.zppchallenges.challenge.Selection.Active;
import dev.nandi0813.zppchallenges.config.Text;
import dev.nandi0813.zppchallenges.data.PlayerData;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

/** The challenges of one category, each with a status item below it. */
final class CategoryMenu extends Menu {

    private static final int BAR_LENGTH = 10;
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private final Category category;
    private int page;

    CategoryMenu(ZPPChallenges plugin, Player viewer, PlayerData data, Category category, int page) {
        super(plugin, viewer, data, 6, plugin.guis().title("CATEGORY", "category", plugin.guis().text("CATEGORIES." + category + ".TITLE")));
        this.category = category;
        this.page = page;
    }

    /** The number as shown in menus, empty for a challenge with one level. */
    static String levelName(Challenge challenge, int number) {
        if (challenge.levels().size() == 1) return "";
        return number <= ROMAN.length ? ROMAN[number - 1] : String.valueOf(number);
    }

    @Override
    protected void draw() {
        List<Challenge> all = plugin.challenges().in(category);
        int pages = Math.max(1, (all.size() + Layout.PAGE - 1) / Layout.PAGE);
        page = Math.clamp(page, 0, pages - 1);
        List<Challenge> shown = all.subList(page * Layout.PAGE, Math.min(all.size(), (page + 1) * Layout.PAGE));
        List<Active> active = plugin.selection().active(viewer, data);

        set(gui().slot("CATEGORY.HEADER"), gui().icon("CATEGORIES." + category, Map.of("status", List.of())), null);
        List<Integer> slots = Layout.slots(shown.size(), 1, 3);
        for (int i = 0; i < shown.size(); i++) challenge(slots.get(i), shown.get(i), active);

        backButton();
        closeButton();
        if (page > 0) button("CATEGORY.PREVIOUS", click -> turn(-1), "page", page, "pages", pages);
        if (page < pages - 1) button("CATEGORY.NEXT", click -> turn(1), "page", page + 2, "pages", pages);
        button("CATEGORY.TOTAL", null, "bonus", plugin.selection().bonus(active), "active", active.size(),
                "max", plugin.settings().maxActive(), "cap", plugin.settings().maxBonus());
    }

    private void turn(int by) {
        page += by;
        gui().sound(viewer, "PAGE");
        redraw();
    }

    private void challenge(int slot, Challenge challenge, List<Active> active) {
        boolean on = active.stream().anyMatch(entry -> entry.challenge() == challenge);
        String denial = on ? (Selection.inMatch(viewer) ? plugin.messages().raw("DENIED.IN-MATCH") : null)
                : plugin.selection().denial(viewer, data, challenge);
        String state = on ? "ACTIVE" : denial == null ? "INACTIVE" : "LOCKED";
        int selected = Math.clamp(data.level(challenge.id()), 1, challenge.levels().size());

        List<String> hints = new ArrayList<>();
        if (denial != null) hints.add(Text.fill(gui().text("CATEGORY.HINT-DENIED"), "reason", denial));
        else {
            hints.add(gui().text(on ? "CATEGORY.HINT-TURN-OFF" : "CATEGORY.HINT-TURN-ON"));
            if (challenge.levels().size() > 1) hints.add(gui().text("CATEGORY.HINT-LEVEL"));
        }
        var icon = gui().icon(challenge.icon(), "CATEGORY.CHALLENGE",
                Map.of("description", challenge.description(), "levels", levels(challenge, selected),
                        "progress", progress(challenge), "hints", hints),
                "challenge", challenge.name(), "color", gui().text("CATEGORY.COLORS." + state),
                "category", gui().text("CATEGORIES." + category + ".TITLE"));
        set(slot, GuiConfig.glowing(icon, on), click -> clicked(challenge, on, click));
        set(slot + 9, gui().icon("CATEGORY.STATUS." + state, NO_BLOCKS, "reason", denial == null ? "" : denial),
                click -> clicked(challenge, on, click));
    }

    private List<String> levels(Challenge challenge, int selected) {
        if (challenge.levels().size() == 1)
            return List.of(Text.fill(gui().text("CATEGORY.SINGLE-LEVEL"), "bonus", challenge.level(1).bonus()));
        List<String> lines = new ArrayList<>(gui().config().getStringList("CATEGORY.LEVEL-HEADER"));
        for (int number = 1; number <= challenge.levels().size(); number++) {
            Challenge.Level level = challenge.level(number);
            lines.add(Text.fill(gui().text(number == selected ? "CATEGORY.LEVEL-SELECTED" : "CATEGORY.LEVEL"),
                    "level", levelName(challenge, number), "label", level.label(), "bonus", level.bonus()));
        }
        return lines;
    }

    private List<String> progress(Challenge challenge) {
        int wins = data.wins(challenge.id());
        var next = plugin.rewards().next(wins);
        if (next == null) return List.of(Text.fill(gui().text("CATEGORY.WINS"), "wins", wins));
        return gui().config().getStringList("CATEGORY.MILESTONE").stream()
                .map(line -> Text.fill(line, "wins", wins, "goal", next.wins(), "xp", next.xp(),
                        "bar", Text.bar(wins, next.wins(), BAR_LENGTH, gui().text("BAR.FILLED"), gui().text("BAR.EMPTY"))))
                .toList();
    }

    private void clicked(Challenge challenge, boolean on, ClickType click) {
        Selection selection = plugin.selection();
        if (Selection.inMatch(viewer) || !Selection.permitted(viewer, challenge)) {
            gui().sound(viewer, "DENIED");
            return;
        }
        if (click.isRightClick()) {
            if (challenge.levels().size() < 2) return;
            selection.nextLevel(data, challenge);
            gui().sound(viewer, "LEVEL");
        } else if (on) {
            selection.turnOff(data, challenge);
            gui().sound(viewer, "TURN-OFF");
        } else if (selection.denial(viewer, data, challenge) != null) {
            gui().sound(viewer, "DENIED");
        } else {
            selection.turnOn(viewer, data, challenge);
            gui().sound(viewer, "TURN-ON");
        }
        redraw();
    }
}
