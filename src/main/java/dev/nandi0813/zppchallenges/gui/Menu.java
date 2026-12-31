package dev.nandi0813.zppchallenges.gui;

import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.data.PlayerData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/** A chest menu with a glass border. Redrawing keeps it open. */
abstract class Menu implements InventoryHolder {

    protected static final Map<String, List<String>> NO_BLOCKS = Map.of();

    protected final ZPPChallenges plugin;
    protected final Player viewer;
    protected final PlayerData data;
    private final Inventory inventory;
    private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();

    protected Menu(ZPPChallenges plugin, Player viewer, PlayerData data, int rows, Component title) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.data = data;
        this.inventory = Bukkit.createInventory(this, rows * 9, title);
    }

    protected abstract void draw();

    final void open() {
        redraw();
        viewer.openInventory(inventory);
    }

    protected final void redraw() {
        actions.clear();
        inventory.clear();
        ItemStack border = gui().icon("BORDER", NO_BLOCKS);
        int rows = inventory.getSize() / 9;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            int row = slot / 9;
            int column = slot % 9;
            if (row == 0 || row == rows - 1 || column == 0 || column == 8) inventory.setItem(slot, border);
        }
        draw();
    }

    protected final GuiConfig gui() {
        return plugin.guis();
    }

    /** A slot outside the menu hides the icon. */
    protected final void set(int slot, ItemStack icon, Consumer<ClickType> action) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        inventory.setItem(slot, icon);
        if (action != null) actions.put(slot, action);
        else actions.remove(slot);
    }

    protected final void button(String path, Consumer<ClickType> action, Object... pairs) {
        set(gui().slot(path), gui().icon(path, NO_BLOCKS, pairs), action);
    }

    protected final void closeButton() {
        button("CLOSE", click -> viewer.closeInventory());
    }

    protected final void backButton() {
        button("BACK", click -> {
            gui().sound(viewer, "PAGE");
            new MainMenu(plugin, viewer, data).open();
        });
    }

    final void click(int slot, ClickType type) {
        Consumer<ClickType> action = actions.get(slot);
        if (action != null) action.accept(type);
    }

    @Override
    public final Inventory getInventory() {
        return inventory;
    }
}
