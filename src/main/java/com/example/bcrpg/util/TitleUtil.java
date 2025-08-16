package com.example.bcrpg.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public final class TitleUtil {
    private TitleUtil() {}

    public static void sendTitle(ServerPlayer sp, Component title, Component subtitle,
                                 int fadeIn, int stay, int fadeOut,
                                 SoundEvent sound) {
        if (sp == null || sp.connection == null) return;
        sp.connection.send(new ClientboundClearTitlesPacket(true));
        sp.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        if (subtitle != null) sp.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        if (title != null)    sp.connection.send(new ClientboundSetTitleTextPacket(title));
        if (sound != null) sp.playNotifySound(sound, SoundSource.PLAYERS, 0.9f, 1.0f);
    }

    public static Component gold(String s)   { return Component.literal(s).withStyle(ChatFormatting.GOLD); }
    public static Component green(String s)  { return Component.literal(s).withStyle(ChatFormatting.GREEN); }
    public static Component red(String s)    { return Component.literal(s).withStyle(ChatFormatting.RED); }
    public static Component gray(String s)   { return Component.literal(s).withStyle(ChatFormatting.GRAY); }
}

