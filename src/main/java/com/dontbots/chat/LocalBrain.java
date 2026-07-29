package com.dontbots.chat;

import com.dontbots.DontBots;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Offline brain. No internet, no API key, no lag: picks a line from the
 * configured corpus, keeps the topic consistent and addresses the right guy.
 */
public class LocalBrain implements ChatBrain {

    private final DontBots plugin;
    private final Random random = new Random();

    public LocalBrain(DontBots plugin) {
        this.plugin = plugin;
    }

    @Override
    public void think(BotContext context, Consumer<String> reply) {
        reply.accept(build(context));
    }

    public String build(BotContext context) {
        switch (context.getKind()) {
            case GREETING:
                return fill(pick(list("brain.greetings")), context);
            case REPLY_TO_PLAYER:
                return fill(pick(list("brain.player-replies")), context);
            case REPLY_TO_BOT:
                return fill(pick(topicList(context.getTopic(), "replies")), context);
            case OPENER:
            default:
                return fill(pick(topicList(context.getTopic(), "openers")), context);
        }
    }

    public List<String> topics() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("brain.topics");
        if (section == null) return Collections.singletonList("smalltalk");
        List<String> keys = new ArrayList<>(section.getKeys(false));
        if (keys.isEmpty()) keys.add("smalltalk");
        return keys;
    }

    public String randomTopic() {
        List<String> topics = topics();
        return topics.get(random.nextInt(topics.size()));
    }

    /* ------------------------------------------------------------------ */

    private List<String> topicList(String topic, String node) {
        List<String> lines = list("brain.topics." + topic + "." + node);
        if (lines.isEmpty()) lines = list("brain.topics.smalltalk." + node);
        return lines;
    }

    private List<String> list(String path) {
        return plugin.getConfig().getStringList(path);
    }

    private String pick(List<String> lines) {
        if (lines == null || lines.isEmpty()) return "...";
        return lines.get(random.nextInt(lines.size()));
    }

    private String fill(String line, BotContext context) {
        return line.replace("{who}", context.getAddressee())
                .replace("{me}", context.getSpeaker().getName())
                .replace("{topic}", context.getTopic() == null ? "" : context.getTopic());
    }
}
