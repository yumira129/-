package com.dontbots.tab;

import com.dontbots.DontBots;
import com.dontbots.FakeBot;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Thin facade so the rest of the plugin never touches ProtocolLib classes
 * directly - the server stays alive even when ProtocolLib is missing.
 */
public class TabListHandler {

    public interface Backend {
        void show(FakeBot bot, Player viewer);
        void hide(FakeBot bot, Player viewer);
        void updatePing(FakeBot bot, Player viewer);
    }

    private final Backend backend;

    public TabListHandler(DontBots plugin) {
        Backend chosen = null;
        if (Bukkit.getPluginManager().getPlugin("ProtocolLib") != null) {
            try {
                chosen = new ProtocolLibBackend(plugin);
            } catch (Throwable t) {
                plugin.getLogger().warning("Could not hook ProtocolLib: " + t);
            }
        }
        this.backend = chosen;
    }

    public boolean isAvailable() {
        return backend != null;
    }

    public void show(FakeBot bot, Player viewer) {
        if (backend != null) backend.show(bot, viewer);
    }

    public void hide(FakeBot bot, Player viewer) {
        if (backend != null) backend.hide(bot, viewer);
    }

    public void updatePing(FakeBot bot, Player viewer) {
        if (backend != null) backend.updatePing(bot, viewer);
    }
}
