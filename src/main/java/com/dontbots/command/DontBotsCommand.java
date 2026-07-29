package com.dontbots.command;

import com.dontbots.BotManager;
import com.dontbots.DontBots;
import com.dontbots.FakeBot;
import com.dontbots.chat.ConversationEngine;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class DontBotsCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUB =
            Arrays.asList("add", "remove", "list", "say", "topic", "reload");

    private final DontBots plugin;
    private final BotManager bots;
    private final ConversationEngine engine;

    public DontBotsCommand(DontBots plugin, BotManager bots, ConversationEngine engine) {
        this.plugin = plugin;
        this.bots = bots;
        this.engine = engine;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("dontbots.admin")) {
            msg(sender, "&cNo permission.");
            return true;
        }
        if (args.length == 0) {
            help(sender, label);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "add": {
                if (args.length < 2) {
                    msg(sender, "&cUsage: /" + label + " add <nick> [persona...]");
                    return true;
                }
                String persona = args.length > 2
                        ? String.join(" ", Arrays.copyOfRange(args, 2, args.length))
                        : "regular minecraft player";
                FakeBot bot = bots.spawn(args[1], persona);
                msg(sender, bot == null
                        ? "&cThat nickname is taken already."
                        : "&aSpawned &f" + bot.getName() + "&a in the tab list.");
                return true;
            }
            case "remove": {
                if (args.length < 2) {
                    msg(sender, "&cUsage: /" + label + " remove <nick>");
                    return true;
                }
                msg(sender, bots.despawn(args[1])
                        ? "&aRemoved &f" + args[1]
                        : "&cNo such bot.");
                return true;
            }
            case "list": {
                if (bots.getBots().isEmpty()) {
                    msg(sender, "&7No bots online.");
                    return true;
                }
                msg(sender, "&bBots (" + bots.getBots().size() + "):");
                for (FakeBot bot : bots.getBots()) {
                    msg(sender, "&8- &f" + bot.getName() + " &7" + bot.getPing() + "ms &8| &7" + bot.getPersona());
                }
                return true;
            }
            case "say": {
                if (args.length < 3) {
                    msg(sender, "&cUsage: /" + label + " say <nick> <message>");
                    return true;
                }
                FakeBot bot = bots.byName(args[1]);
                if (bot == null) {
                    msg(sender, "&cNo such bot.");
                    return true;
                }
                bots.say(bot, String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
                return true;
            }
            case "topic": {
                if (args.length < 2) {
                    msg(sender, "&7Current topic: &f" + engine.getTopic()
                            + " &8| &7available: &f" + String.join(", ", engine.availableTopics()));
                    return true;
                }
                engine.forceTopic(args[1]);
                msg(sender, "&aTopic switched to &f" + args[1]);
                return true;
            }
            case "reload": {
                plugin.reloadEverything();
                msg(sender, "&aConfig reloaded, " + bots.getBots().size() + " bots respawned.");
                return true;
            }
            default:
                help(sender, label);
                return true;
        }
    }

    private void help(CommandSender sender, String label) {
        msg(sender, "&b&lDontBots");
        msg(sender, "&8/&f" + label + " add <nick> [persona] &7- spawn a fake player");
        msg(sender, "&8/&f" + label + " remove <nick> &7- delete one");
        msg(sender, "&8/&f" + label + " list &7- who is fake right now");
        msg(sender, "&8/&f" + label + " say <nick> <text> &7- make it speak");
        msg(sender, "&8/&f" + label + " topic [name] &7- steer the conversation");
        msg(sender, "&8/&f" + label + " reload &7- reload config.yml");
    }

    private void msg(CommandSender sender, String text) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', text));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return SUB.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("remove") || sub.equals("say")) {
                return bots.getBots().stream().map(FakeBot::getName)
                        .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
            if (sub.equals("topic")) {
                return engine.availableTopics().stream()
                        .filter(n -> n.startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }
        return new ArrayList<>();
    }
}
