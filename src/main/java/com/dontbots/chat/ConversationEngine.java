package com.dontbots.chat;

import com.dontbots.BotManager;
import com.dontbots.DontBots;
import com.dontbots.FakeBot;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Drives the whole social life of the fake players: opens topics, keeps a
 * conversation thread going for a few turns, answers real players.
 */
public class ConversationEngine {

    private final DontBots plugin;
    private final BotManager bots;
    private final LocalBrain local;

    private ChatBrain brain;
    private BukkitTask task;

    private final Deque<String> history = new ArrayDeque<>();
    private String topic;
    private int turnsLeft;
    private FakeBot lastSpeaker;
    private long nextTurnAt;
    private boolean pending;

    public ConversationEngine(DontBots plugin, BotManager bots) {
        this.plugin = plugin;
        this.bots = bots;
        this.local = new LocalBrain(plugin);
        this.brain = pickBrain();
    }

    private ChatBrain pickBrain() {
        if (plugin.getConfig().getBoolean("ai.enabled", false)) {
            plugin.getLogger().info("AI brain enabled (" + plugin.getConfig().getString("ai.model") + ").");
            return new AiBrain(plugin, local);
        }
        return local;
    }

    public void reload() {
        this.brain = pickBrain();
        history.clear();
        topic = null;
        turnsLeft = 0;
        lastSpeaker = null;
        pending = false;
    }

    public void start() {
        stop();
        scheduleNextTurn();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 100L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /* ------------------------------------------------------------------ */

    private void tick() {
        if (pending) return;
        if (System.currentTimeMillis() < nextTurnAt) return;
        if (bots.getBots().isEmpty()) return;
        // Nobody around to read it - stay quiet and save resources.
        if (Bukkit.getOnlinePlayers().isEmpty()) {
            scheduleNextTurn();
            return;
        }

        if (turnsLeft <= 0 || lastSpeaker == null) {
            openNewThread();
        } else {
            continueThread();
        }
    }

    private void openNewThread() {
        FakeBot speaker = bots.randomBot();
        if (speaker == null) return;
        topic = local.randomTopic();
        turnsLeft = ThreadLocalRandom.current().nextInt(
                Math.max(1, plugin.getConfig().getInt("chat.min-turns", 2)),
                Math.max(2, plugin.getConfig().getInt("chat.max-turns", 6)) + 1);
        FakeBot other = bots.randomBotExcept(speaker);
        speak(new BotContext(speaker, BotContext.Kind.OPENER, topic,
                other == null ? "" : other.getName(), "", snapshot()));
    }

    private void continueThread() {
        FakeBot speaker = bots.randomBotExcept(lastSpeaker);
        if (speaker == null) speaker = bots.randomBot();
        if (speaker == null) return;
        String last = history.isEmpty() ? "" : history.peekLast();
        speak(new BotContext(speaker, BotContext.Kind.REPLY_TO_BOT, topic,
                lastSpeaker.getName(), stripName(last), snapshot()));
    }

    /** Asks the brain for a line, then delivers it after a human-ish typing delay. */
    private void speak(BotContext context) {
        pending = true;
        brain.think(context, line -> {
            if (line == null || line.isEmpty()) {
                pending = false;
                scheduleNextTurn();
                return;
            }
            long delay = 20L * ThreadLocalRandom.current().nextInt(
                    Math.max(1, plugin.getConfig().getInt("chat.typing-min", 2)),
                    Math.max(2, plugin.getConfig().getInt("chat.typing-max", 7)) + 1);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                bots.say(context.getSpeaker(), line);
                remember(context.getSpeaker().getName(), line);
                lastSpeaker = context.getSpeaker();
                if (context.getKind() == BotContext.Kind.OPENER
                        || context.getKind() == BotContext.Kind.REPLY_TO_BOT) {
                    turnsLeft--;
                }
                pending = false;
                scheduleNextTurn();
            }, delay);
        });
    }

    private void scheduleNextTurn() {
        int min = Math.max(3, plugin.getConfig().getInt("chat.min-delay", 25));
        int max = Math.max(min + 1, plugin.getConfig().getInt("chat.max-delay", 70));
        nextTurnAt = System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(min, max) * 1000L;
    }

    /* ---------------------------- reactions ---------------------------- */

    public void onPlayerChat(Player player, String message) {
        if (bots.getBots().isEmpty()) return;
        remember(player.getName(), message);

        String lower = message.toLowerCase();
        FakeBot mentioned = null;
        for (FakeBot bot : bots.getBots()) {
            if (lower.contains(bot.getName().toLowerCase())) {
                mentioned = bot;
                break;
            }
        }

        int chance = mentioned != null
                ? plugin.getConfig().getInt("chat.reply-to-mention-chance", 90)
                : plugin.getConfig().getInt("chat.reply-random-chance", 12);
        if (ThreadLocalRandom.current().nextInt(100) >= chance) return;

        FakeBot responder = mentioned != null ? mentioned : bots.randomBot();
        if (responder == null) return;

        final FakeBot finalResponder = responder;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (pending) return;
            topic = topic == null ? local.randomTopic() : topic;
            speak(new BotContext(finalResponder, BotContext.Kind.REPLY_TO_PLAYER, topic,
                    player.getName(), message, snapshot()));
        });
    }

    public void onPlayerJoin(Player player) {
        FakeBot bot = bots.randomBot();
        if (bot == null) return;
        if (ThreadLocalRandom.current().nextInt(100) >= 70) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (pending || !player.isOnline()) return;
            speak(new BotContext(bot, BotContext.Kind.GREETING,
                    topic == null ? local.randomTopic() : topic,
                    player.getName(), "", snapshot()));
        }, 60L);
    }

    /** /dontbots topic <name> - force a subject right now. */
    public void forceTopic(String newTopic) {
        this.topic = newTopic;
        this.turnsLeft = 0;
        this.lastSpeaker = null;
        this.nextTurnAt = 0;
    }

    public String getTopic() {
        return topic;
    }

    public List<String> availableTopics() {
        return local.topics();
    }

    /* ------------------------------------------------------------------ */

    private void remember(String who, String what) {
        history.addLast(who + ": " + what);
        while (history.size() > 8) {
            history.pollFirst();
        }
    }

    private List<String> snapshot() {
        return new ArrayList<>(history);
    }

    private String stripName(String line) {
        int i = line.indexOf(": ");
        return i < 0 ? line : line.substring(i + 2);
    }
}
