package com.example.bcrpg.quests.log;

import com.example.bcrpg.BCRpg;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Recopie notre NBT custom lors d’un clone de joueur (mort/changement de dimension). */
@Mod.EventBusSubscriber(modid = BCRpg.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class QuestLogEvents {

    /** BCRpg enregistre explicitement une instance => constructeur public requis. */
    public QuestLogEvents() {}

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        if (e.getOriginal() == null || e.getEntity() == null) return;
        String key = QuestLogProvider.ID.toString();
        CompoundTag src = e.getOriginal().getPersistentData().getCompound(key);
        if (!src.isEmpty()) {
            e.getEntity().getPersistentData().put(key, src.copy());
        }
    }
}

