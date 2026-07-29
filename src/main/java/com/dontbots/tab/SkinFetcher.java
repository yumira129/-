package com.dontbots.tab;

import com.dontbots.DontBots;
import com.dontbots.FakeBot;
import org.bukkit.Bukkit;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/** Pulls a real skin from Mojang so the fake player looks like a real one. */
public final class SkinFetcher {

    private SkinFetcher() {
    }

    public static void applyAsync(DontBots plugin, FakeBot bot, String sourceNick, Runnable whenDone) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String uuidJson = read("https://api.mojang.com/users/profiles/minecraft/" + sourceNick);
                String id = between(uuidJson, "\"id\"", ",");
                if (id == null) id = between(uuidJson, "\"id\"", "}");
                if (id == null) return;
                id = id.replace(":", "").replace("\"", "").trim();

                String profileJson = read("https://sessionserver.mojang.com/session/minecraft/profile/"
                        + id + "?unsigned=false");
                String value = quoted(profileJson, "\"value\"");
                String signature = quoted(profileJson, "\"signature\"");
                if (value == null || signature == null) return;

                bot.setSkin(value, signature);
                Bukkit.getScheduler().runTask(plugin, whenDone);
            } catch (Throwable t) {
                plugin.getLogger().warning("Skin fetch failed for " + sourceNick + ": " + t.getMessage());
            }
        });
    }

    private static String read(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(6000);
        try (Scanner scanner = new Scanner(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            scanner.useDelimiter("\\A");
            return scanner.hasNext() ? scanner.next() : "";
        }
    }

    private static String between(String source, String key, String end) {
        int i = source.indexOf(key);
        if (i < 0) return null;
        int j = source.indexOf(end, i + key.length());
        if (j < 0) j = source.length();
        return source.substring(i + key.length(), j);
    }

    /** Grabs the string value that follows "key": in a flat json payload. */
    private static String quoted(String source, String key) {
        int i = source.indexOf(key);
        if (i < 0) return null;
        int open = source.indexOf('"', source.indexOf(':', i + key.length()) + 1);
        if (open < 0) return null;
        int close = source.indexOf('"', open + 1);
        if (close < 0) return null;
        return source.substring(open + 1, close);
    }
}
