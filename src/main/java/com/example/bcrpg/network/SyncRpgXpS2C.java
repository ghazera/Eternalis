package com.example.bcrpg.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** S2C: synchro XP Etheriumy (affichage client si besoin). */
public class SyncRpgXpS2C {
    public final long xp;
    public SyncRpgXpS2C(long xp) { this.xp = xp; }

    public static void encode(SyncRpgXpS2C m, FriendlyByteBuf b) { b.writeVarLong(m.xp); }
    public static SyncRpgXpS2C decode(FriendlyByteBuf b) { return new SyncRpgXpS2C(b.readVarLong()); }

    public static void handle(SyncRpgXpS2C m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.example.bcrpg.client.ClientPacketHandlers.onSyncRpgXp(m))
        );
        ctx.get().setPacketHandled(true);
    }
}

