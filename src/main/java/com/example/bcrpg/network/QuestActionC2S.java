package com.example.bcrpg.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** C2S: action depuis l'UI -> exécute la commande serveur correspondante. */
public class QuestActionC2S {
    public enum Kind { ACCEPT, ABANDON, CLAIM }
    public final Kind kind;
    public final String questId;

    public QuestActionC2S(Kind kind, String questId) {
        this.kind = kind; this.questId = questId;
    }

    public static void encode(QuestActionC2S msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.kind);
        buf.writeUtf(msg.questId);
    }
    public static QuestActionC2S decode(FriendlyByteBuf buf) {
        Kind k = buf.readEnum(Kind.class);
        String id = buf.readUtf();
        return new QuestActionC2S(k, id);
    }
    public static void handle(QuestActionC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) {
            String base = switch (msg.kind) {
                case ACCEPT -> "quest accept ";
                case ABANDON -> "quest abandon ";
                case CLAIM -> "quest claim ";
            };
            sp.getServer().getCommands().performPrefixedCommand(sp.createCommandSourceStack(), base + msg.questId);
        }
        ctx.get().setPacketHandled(true);
    }
}

