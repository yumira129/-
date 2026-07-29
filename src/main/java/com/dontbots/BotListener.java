package com.dontbots;

import com.dontbots.chat.ConversationEngine;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.ServerListPingEvent;

public class BotListener implements Listener {

    private final DontBots plugin;
    private final BotManager bots;
    private final ConversationEngine engine;

    public BotListener(DontBots plugin, BotManager bots, ConversationEngine engine) {
        this.plugin = plugin;
        this.bots = bots;
        this.engine = engine;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Tab entries are per-viewer, so every joining player gets his own copy.
        Bukkit.getScheduler().runTaskLater(plugin, () -> bots.showAllTo(event.getPlayer()), 20L);
        engine.onPlayerJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        engine.onPlayerChat(event.getPlayer(), event.getMessage());
    }

    @EventHandler
    public void onPing(ServerListPingEvent event) {
        if (!plugin.getConfig().getBoolean("tab.fake-player-count", true)) return;
        try {
            event.setMaxPlayers(Math.max(event.getMaxPlayers(),
                    Bukkit.getOnlinePlayers().size() + bots.getBots().size() + 1));
        } catch (Throwable ignored) {
            // some forks lock this down, not worth crashing over
        }
    }
}
