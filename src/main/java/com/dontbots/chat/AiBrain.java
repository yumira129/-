package com.dontbots.chat;

import com.dontbots.DontBots;
import org.bukkit.Bukkit;

import java.io.OutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;
import java.util.function.Consumer;

/**
 * Talks to any OpenAI-compatible endpoint (OpenAI, OpenRouter, Groq, Ollama,
 * LM Studio...). Always async, always falls back to the offline brain so a dead
 * API key can never freeze the server.
 */
public class AiBrain implements ChatBrain {

    private final DontBots plugin;
    private final LocalBrain fallback;

    public AiBrain(DontBots plugin, LocalBrain fallback) {
        this.plugin = plugin;
        this.fallback = fallback;
    }

    @Override
    public void think(BotContext context, Consumer<String> reply) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String line = null;
            try {
                line = request(context);
            } catch (Throwable t) {
                plugin.getLogger().warning("AI request failed (" + t.getMessage() + "), using offline brain.");
            }
            final String result = clean(line != null && !line.isEmpty() ? line : fallback.build(context));
            Bukkit.getScheduler().runTask(plugin, () -> reply.accept(result));
        });
    }

    /* ------------------------------------------------------------------ */

    private String request(BotContext context) throws Exception {
        String key = plugin.getConfig().getString("ai.api-key", "");
        String url = plugin.getConfig().getString("ai.base-url", "");
        if (url == null || url.isEmpty()) return null;

        String system = String.valueOf(plugin.getConfig().getString("ai.system-prompt", ""))
                .replace("{name}", context.getSpeaker().getName())
                .replace("{persona}", context.getSpeaker().getPersona());

        StringBuilder user = new StringBuilder();
        user.append("Topic: ").append(context.getTopic() == null ? "random" : context.getTopic()).append(". ");
        List<String> history = context.getHistory();
        if (history != null && !history.isEmpty()) {
            user.append("Recent chat:\n");
            for (String h : history) {
                user.append(h).append('\n');
            }
        }
        switch (context.getKind()) {
            case GREETING:
                user.append("Greet the player ").append(context.getAddressee()).append(" who just joined.");
                break;
            case REPLY_TO_PLAYER:
            case REPLY_TO_BOT:
                user.append("Answer ").append(context.getAddressee())
                        .append(" who said: \"").append(context.getLastMessage()).append("\".");
                break;
            default:
                user.append("Start a new short conversation about it.");
        }

        String body = "{\"model\":\"" + esc(plugin.getConfig().getString("ai.model", "gpt-4o-mini")) + "\","
                + "\"temperature\":" + plugin.getConfig().getDouble("ai.temperature", 0.9) + ","
                + "\"max_tokens\":" + plugin.getConfig().getInt("ai.max-tokens", 60) + ","
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + esc(system) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + esc(user.toString()) + "\"}]}";

        int timeout = plugin.getConfig().getInt("ai.timeout-ms", 8000);
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (key != null && !key.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + key);
        }
        conn.setConnectTimeout(timeout);
        conn.setReadTimeout(timeout);
        conn.setDoOutput(true);
        try (OutputStream out = conn.getOutputStream()) {
            out.write(body.getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String response;
        try (Scanner scanner = new Scanner(stream, StandardCharsets.UTF_8.name())) {
            scanner.useDelimiter("\\A");
            response = scanner.hasNext() ? scanner.next() : "";
        }
        if (code >= 400) {
            plugin.getLogger().warning("AI endpoint returned " + code + ": " + trim(response));
            return null;
        }
        return extractContent(response);
    }

    /** Minimal, dependency-free pull of choices[0].message.content. */
    private String extractContent(String json) {
        int idx = json.indexOf("\"content\"");
        if (idx < 0) return null;
        int open = json.indexOf('"', json.indexOf(':', idx + 9) + 1);
        if (open < 0) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = open + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(++i);
                switch (next) {
                    case 'n': sb.append(' '); break;
                    case 'u':
                        if (i + 4 < json.length()) {
                            sb.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                            i += 4;
                        }
                        break;
                    default: sb.append(next);
                }
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    private String clean(String line) {
        String out = line.replace('\n', ' ').replace("\"", "").trim();
        if (out.length() > 120) out = out.substring(0, 120);
        return out;
    }

    private String trim(String s) {
        return s.length() > 200 ? s.substring(0, 200) : s;
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "").replace("\t", " ");
    }
}
