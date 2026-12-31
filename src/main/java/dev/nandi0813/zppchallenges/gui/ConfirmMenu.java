package dev.nandi0813.zppchallenges.gui;

import dev.nandi0813.zppchallenges.ZPPChallenges;
import dev.nandi0813.zppchallenges.challenge.Selection;
import dev.nandi0813.zppchallenges.data.PlayerData;
import org.bukkit.entity.Player;

/** Asks before all challenges are switched off. */
final class ConfirmMenu extends Menu {

    ConfirmMenu(ZPPChallenges plugin, Player viewer, PlayerData data) {
        super(plugin, viewer, data, 3, plugin.guis().title("CONFIRM"));
    }

    @Override
    protected void draw() {
        button("CONFIRM.ACCEPT", click -> {
            boolean allowed = !Selection.inMatch(viewer);
            if (allowed) plugin.selection().clear(data);
            gui().sound(viewer, allowed ? "TURN-OFF" : "DENIED");
            new MainMenu(plugin, viewer, data).open();
        });
        button("CONFIRM.CANCEL", click -> {
            gui().sound(viewer, "PAGE");
            new MainMenu(plugin, viewer, data).open();
        });
    }
}
