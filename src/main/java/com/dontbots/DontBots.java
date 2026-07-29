package com.dontbots;

import com.dontbots.chat.ConversationEngine;
import com.dontbots.command.DontBotsCommand;
import com.dontbots.tab.TabListHandler;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class DontBots extends JavaPlugin {

    private static DontBots instance;

    private TabListHandler tabListHandler;
    private BotManager botManager;
    private ConversationEngine engine;

    public static DontBots get() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.tabListHandler = new TabListHandler(this);
        if (!tabListHandler.isAvailable()) {
            getLogger().warning("ProtocolLib not found - bots will chat but will NOT appear in the tab list.");
            getLogger().warning("Install ProtocolLib: https://www.spigotmc.org/resources/protocollib.1997/");
        }

        this.botManager = new BotManager(this, tabListHandler);
        this.engine = new ConversationEngine(this, botManager);

        botManager.loadFromConfig();

        DontBotsCommand command = new DontBotsCommand(this, botManager, engine);
        getCommand("dontbots").setExecutor(command);
        getCommand("dontbots").setTabCompleter(command);

        Bukkit.getPluginManager().registerEvents(new BotListener(this, botManager, engine), this);

        engine.start();
        botManager.startPingTask();

        getLogger().info("DontBots enabled with " + botManager.getBots().size() + " fake players.");
    }

    @Override
    public void onDisable() {
        if (engine != null) engine.stop();
        if (botManager != null) botManager.despawnAll();
        Bukkit.getScheduler().cancelTasks(this);
    }

    public void reloadEverything() {
        engine.stop();
        botManager.despawnAll();
        reloadConfig();
        botManager.loadFromConfig();
        engine.reload();
        engine.start();
        botManager.startPingTask();
    }

    public BotManager getBotManager() {
        return botManager;
    }

    public TabListHandler getTabListHandler() {
        return tabListHandler;
    }

    public ConversationEngine getEngine() {
        return engine;
    }
}
