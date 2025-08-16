package com.example.bcrpg.network;

import com.example.bcrpg.shop.ServerShopRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ShopRequestC2S {
    public ShopRequestC2S() {}
    public static void encode(ShopRequestC2S m, FriendlyByteBuf b) {}
    public static ShopRequestC2S decode(FriendlyByteBuf b) { return new ShopRequestC2S(); }
    public static void handle(ShopRequestC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) { ctx.get().setPacketHandled(true); return; }
        var reg = ServerShopRegistry.get(sp.server);
        Net.CHANNEL.sendTo(new SyncShopS2C(reg.toPacketEntries()), sp.connection.connection, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT);
        ctx.get().setPacketHandled(true);
    }
}

