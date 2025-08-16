package com.example.bcrpg.network;

import com.example.bcrpg.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class OpenQuestsScreenS2C {

    public static void encode(OpenQuestsScreenS2C msg, FriendlyByteBuf buf) {}
    public static OpenQuestsScreenS2C decode(FriendlyByteBuf buf) { return new OpenQuestsScreenS2C(); }

    public static void handle(OpenQuestsScreenS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientHooks.openQuestsScreen();
            }
        });
        ctx.get().setPacketHandled(true);
    }
}


