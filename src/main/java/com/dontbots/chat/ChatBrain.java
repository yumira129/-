package com.dontbots.chat;

import java.util.function.Consumer;

/** Anything that can turn a conversation context into one chat line. */
public interface ChatBrain {
    void think(BotContext context, Consumer<String> reply);
}
