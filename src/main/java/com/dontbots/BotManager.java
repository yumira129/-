package com.dontbots;

import com.dontbots.tab.SkinFetcher;
import com.dontbots.tab.TabListHandler;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class BotManager {

    private final DontBots plugin;
    private final TabListHandler tab;
    private final Map<String, FakeBot> bots = new LinkedHashMap<>();
    private final Random random = new Random();

    private BukkitTask pingTask;

    public BotManager(DontBots plugin, TabListHandler tab) {
        this.plugin = plugin;
        this.tab = tab;
    }

    /* ------------------------------------------------------------------ */

    public void loadFromConfig() {
        bots.clear();
        List<Map<?, ?>> raw = plugin.getConfig().getMapList("bots");
        for (Map<?, ?> entry : raw) {
            Object name = entry.get("name");
            if (name == null) continue;
            Object persona = entry.get("persona");
            Object skin = entry.get("skin");
            FakeBot bot = spawn(String.valueOf(name), persona == null ? null : String.valueOf(persona));
            if (bot != null && skin != null && !String.valueOf(skin).isEmpty()) {
                SkinFetcher.applyAsync(plugin, bot, String.valueOf(skin), () -> refresh(bot));
            }
        }
    }

    public FakeBot spawn(String name, String persona) {
        if (name.length() > 16) name = name.substring(0, 16);
        if (bots.containsKey(name.toLowerCase())) return null;
        if (Bukkit.getPlayerExact(name) != null) return null;

        FakeBot bot = new FakeBot(name, persona);
        bot.setPing(randomPing());
        bots.put(name.toLowerCase(), bot);

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            tab.show(bot, viewer);
        }
        return bot;
    }

    public boolean despawn(String name) {
        FakeBot bot = bots.remove(name.toLowerCase());
        if (bot == null) return false;
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            tab.hide(bot, viewer);
        }
        return true;
    }

    public void despawnAll() {
        for (FakeBot bot : new ArrayList<>(bots.values())) {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                tab.hide(bot, viewer);
            }
        }
        bots.clear();
        if (pingTask != null) {
            pingTask.cancel();
            pingTask = null;
        }
    }

    public void showAllTo(Player viewer) {
        for (FakeBot bot : bots.values()) {
            tab.show(bot, viewer);
        }
    }

    private void refresh(FakeBot bot) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            tab.hide(bot, viewer);
            tab.show(bot, viewer);
        }
    }

    /* ------------------------------------------------------------------ */

    public void startPingTask() {
        int seconds = Math.max(3, plugin.getConfig().getInt("tab.ping-refresh-seconds", 12));
        if (pingTask != null) pingTask.cancel();
        pingTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (FakeBot bot : bots.values()) {
                bot.setPing(randomPing());
                for (Player viewer : Bukkit.getOnlinePlayers()) {
                    tab.updatePing(bot, viewer);
                }
            }
        }, seconds * 20L, seconds * 20L);
    }

    private int randomPing() {
        int min = plugin.getConfig().getInt("tab.ping-min", 24);
        int max = Math.max(min + 1, plugin.getConfig().getInt("tab.ping-max", 180));
        return ThreadLocalRandom.current().nextInt(min, max);
    }

    /* ------------------------------------------------------------------ */

    /** Sends a message to chat exactly as if the fake player typed it. */
    public void say(FakeBot bot, String message) {
        String format = plugin.getConfig().getString("chat.format", "&7<&f{name}&7> &f{message}");
        String line = ChatColor.translateAlternateColorCodes('&',
                format.replace("{name}", bot.getName()).replace("{message}", message));
        Bukkit.broadcastMessage(line);
        bot.markSpoke();
        if (plugin.getConfig().getBoolean("chat.log-to-console", false)) {
            plugin.getLogger().info("[chat] " + bot.getName() + ": " + message);
        }
    }

    public Collection<FakeBot> getBots() {
        return bots.values();
    }

    public FakeBot byName(String name) {
        return bots.get(name.toLowerCase());
    }

    public FakeBot randomBot() {
        if (bots.isEmpty()) return null;
        List<FakeBot> list = new ArrayList<>(bots.values());
        return list.get(random.nextInt(list.size()));
    }

    public FakeBot randomBotExcept(FakeBot except) {
        if (bots.size() <= 1) return null;
        FakeBot pick;
        int guard = 0;
        do {
            pick = randomBot();
        } while (pick == except && guard++ < 20);
        return pick;
    }

    public ConfigurationSection brain() {
        return plugin.getConfig().getConfigurationSection("brain");
    }
}
