package com.dontbots.tab;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.utility.MinecraftVersion;
import com.comphenix.protocol.wrappers.Converters;
import com.comphenix.protocol.wrappers.EnumWrappers;
import com.comphenix.protocol.wrappers.PlayerInfoData;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.comphenix.protocol.wrappers.WrappedGameProfile;
import com.comphenix.protocol.wrappers.WrappedSignedProperty;
import com.dontbots.DontBots;
import com.dontbots.FakeBot;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.EnumSet;
import java.util.UUID;

/** Builds the PLAYER_INFO packets that make a nickname appear in the tab list. */
public class ProtocolLibBackend implements TabListHandler.Backend {

    private final DontBots plugin;
    private final ProtocolManager pm;
    /** 1.19.3 replaced PLAYER_INFO with PLAYER_INFO_UPDATE / PLAYER_INFO_REMOVE. */
    private final boolean modern;

    public ProtocolLibBackend(DontBots plugin) {
        this.plugin = plugin;
        this.pm = ProtocolLibrary.getProtocolManager();
        this.modern = MinecraftVersion.getCurrentVersion().isAtLeast(new MinecraftVersion("1.19.3"));
    }

    /* ------------------------------------------------------------------ */

    @Override
    public void show(FakeBot bot, Player viewer) {
        try {
            PacketContainer packet = pm.createPacket(PacketType.Play.Server.PLAYER_INFO);
            PlayerInfoData data = infoData(bot);

            if (modern) {
                packet.getPlayerInfoActions().write(0, EnumSet.of(
                        EnumWrappers.PlayerInfoAction.ADD_PLAYER,
                        EnumWrappers.PlayerInfoAction.UPDATE_LISTED,
                        EnumWrappers.PlayerInfoAction.UPDATE_LATENCY,
                        EnumWrappers.PlayerInfoAction.UPDATE_GAME_MODE,
                        EnumWrappers.PlayerInfoAction.UPDATE_DISPLAY_NAME));
                packet.getPlayerInfoDataLists().write(1, Collections.singletonList(data));
            } else {
                packet.getPlayerInfoAction().write(0, EnumWrappers.PlayerInfoAction.ADD_PLAYER);
                packet.getPlayerInfoDataLists().write(0, Collections.singletonList(data));
            }
            pm.sendServerPacket(viewer, packet);
        } catch (Throwable t) {
            plugin.getLogger().warning("show(" + bot.getName() + ") failed: " + t);
        }
    }

    @Override
    public void hide(FakeBot bot, Player viewer) {
        try {
            if (modern) {
                PacketContainer packet = pm.createPacket(PacketType.Play.Server.PLAYER_INFO_REMOVE);
                packet.getLists(Converters.passthrough(UUID.class))
                        .write(0, Collections.singletonList(bot.getUuid()));
                pm.sendServerPacket(viewer, packet);
            } else {
                PacketContainer packet = pm.createPacket(PacketType.Play.Server.PLAYER_INFO);
                packet.getPlayerInfoAction().write(0, EnumWrappers.PlayerInfoAction.REMOVE_PLAYER);
                packet.getPlayerInfoDataLists().write(0, Collections.singletonList(infoData(bot)));
                pm.sendServerPacket(viewer, packet);
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("hide(" + bot.getName() + ") failed: " + t);
        }
    }

    @Override
    public void updatePing(FakeBot bot, Player viewer) {
        try {
            PacketContainer packet = pm.createPacket(PacketType.Play.Server.PLAYER_INFO);
            PlayerInfoData data = infoData(bot);
            if (modern) {
                packet.getPlayerInfoActions().write(0,
                        EnumSet.of(EnumWrappers.PlayerInfoAction.UPDATE_LATENCY));
                packet.getPlayerInfoDataLists().write(1, Collections.singletonList(data));
            } else {
                packet.getPlayerInfoAction().write(0, EnumWrappers.PlayerInfoAction.UPDATE_LATENCY);
                packet.getPlayerInfoDataLists().write(0, Collections.singletonList(data));
            }
            pm.sendServerPacket(viewer, packet);
        } catch (Throwable ignored) {
            // a dropped latency update is cosmetic, ignore
        }
    }

    /* ------------------------------------------------------------------ */

    private PlayerInfoData infoData(FakeBot bot) {
        WrappedGameProfile profile = new WrappedGameProfile(bot.getUuid(), bot.getName());
        if (bot.hasSkin()) {
            profile.getProperties().put("textures",
                    new WrappedSignedProperty("textures", bot.getSkinValue(), bot.getSkinSignature()));
        }
        String template = plugin.getConfig().getString("tab.display-name", "{name}");
        String display = org.bukkit.ChatColor.translateAlternateColorCodes('&',
                template.replace("{name}", bot.getName()));

        return new PlayerInfoData(
                profile.getUUID(),
                bot.getPing(),
                true,
                EnumWrappers.NativeGameMode.SURVIVAL,
                profile,
                WrappedChatComponent.fromText(display));
    }
}
