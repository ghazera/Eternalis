package com.example.bcrpg.network;

import com.example.bcrpg.BCRpg;
import com.example.bcrpg.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Affiche un toast (ACCEPTED / COMPLETED / FAILED) avec un titre côté client. */
public class ShowQuestToastS2C {
    public enum Type { ACCEPTED, COMPLETED, FAILED }

    public final Type type;
    public final String title;

    public ShowQuestToastS2C(Type type, String title) {
        this.type = type;
        this.title = title == null ? "" : title;
    }

    public static void encode(ShowQuestToastS2C msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.type);
        buf.writeUtf(msg.title);
    }

    public static ShowQuestToastS2C decode(FriendlyByteBuf buf) {
        Type t = buf.readEnum(Type.class);
        String s = buf.readUtf();
        return new ShowQuestToastS2C(t, s);
    }

    public static void handle(ShowQuestToastS2C msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        c.enqueueWork(() -> {
            // Proc côté client uniquement
            try {
                ClientHooks.showQuestToast(msg.type, msg.title);
            } catch (Throwable t) {
                BCRpg.LOG.debug("Toast skipped on server dist: {}", t.toString());
            }
        });
        c.setPacketHandled(true);
    }
}

