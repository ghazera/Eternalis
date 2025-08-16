package com.example.bcrpg.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** S2C: synchro de la balance (client peut afficher localement). */
public class SyncWalletS2C {
    public final long balance;
    public SyncWalletS2C(long balance) { this.balance = balance; }

    public static void encode(SyncWalletS2C m, FriendlyByteBuf b) { b.writeVarLong(m.balance); }
    public static SyncWalletS2C decode(FriendlyByteBuf b) { return new SyncWalletS2C(b.readVarLong()); }

    public static void handle(SyncWalletS2C m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.example.bcrpg.client.ClientPacketHandlers.onSyncWallet(m))
        );
        ctx.get().setPacketHandled(true);
    }
}

