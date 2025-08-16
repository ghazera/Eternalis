package com.example.bcrpg.client.keys;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.KeyMapping;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = com.example.bcrpg.BCRpg.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientKeysMod {

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent e) {
        KeysRegistry.OPEN_QUESTS = new KeyMapping("key.bc_rpg.open_quests", GLFW.GLFW_KEY_K, "key.categories.bc_rpg");
        KeysRegistry.OPEN_SHOP   = new KeyMapping("key.bc_rpg.open_shop",   GLFW.GLFW_KEY_O, "key.categories.bc_rpg");
        e.register(KeysRegistry.OPEN_QUESTS);
        e.register(KeysRegistry.OPEN_SHOP);
    }
}

