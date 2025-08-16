package com.example.bcrpg.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** S2C: ouvrir l’écran du shop côté client. */
public class OpenShopScreenS2C {
    public static void encode(OpenShopScreenS2C m, FriendlyByteBuf b) {}
    public static OpenShopScreenS2C decode(FriendlyByteBuf b) { return new OpenShopScreenS2C(); }
    public static void handle(OpenShopScreenS2C m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.example.bcrpg.client.ClientPacketHandlers.onOpenShopScreen())
        );
        ctx.get().setPacketHandled(true);
    }
}

