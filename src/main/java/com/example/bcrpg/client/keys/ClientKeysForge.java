package com.example.bcrpg.client.keys;

import com.example.bcrpg.client.quests.QuestsScreen;
import com.example.bcrpg.client.shop.ShopScreen;
import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.QuestsRequestC2S;
import com.example.bcrpg.network.ShopRequestC2S;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = com.example.bcrpg.BCRpg.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientKeysForge {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (KeysRegistry.OPEN_QUESTS != null) {
            while (KeysRegistry.OPEN_QUESTS.consumeClick()) {
                mc.setScreen(new QuestsScreen());
                Net.CHANNEL.sendToServer(new QuestsRequestC2S());
            }
        }
        if (KeysRegistry.OPEN_SHOP != null) {
            while (KeysRegistry.OPEN_SHOP.consumeClick()) {
                mc.setScreen(new ShopScreen());
                Net.CHANNEL.sendToServer(new ShopRequestC2S());
            }
        }
    }
}

