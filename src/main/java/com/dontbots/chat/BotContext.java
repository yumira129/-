package com.dontbots.chat;

import com.dontbots.FakeBot;

import java.util.List;

/** Everything a brain needs to know to produce the next line. */
public class BotContext {

    public enum Kind { OPENER, REPLY_TO_BOT, REPLY_TO_PLAYER, GREETING }

    private final FakeBot speaker;
    private final Kind kind;
    private final String topic;
    private final String addressee;
    private final String lastMessage;
    private final List<String> history;

    public BotContext(FakeBot speaker, Kind kind, String topic, String addressee,
                      String lastMessage, List<String> history) {
        this.speaker = speaker;
        this.kind = kind;
        this.topic = topic;
        this.addressee = addressee;
        this.lastMessage = lastMessage;
        this.history = history;
    }

    public FakeBot getSpeaker() {
        return speaker;
    }

    public Kind getKind() {
        return kind;
    }

    public String getTopic() {
        return topic;
    }

    public String getAddressee() {
        return addressee == null ? "" : addressee;
    }

    public String getLastMessage() {
        return lastMessage == null ? "" : lastMessage;
    }

    public List<String> getHistory() {
        return history;
    }
}
